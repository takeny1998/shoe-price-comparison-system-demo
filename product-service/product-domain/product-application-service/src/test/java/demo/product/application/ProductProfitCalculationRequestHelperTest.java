package demo.product.application;

import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProfitCalculationStatus;
import demo.product.application.exception.QuoteReferenceMismatchException;
import demo.product.application.ports.input.ProductMessageListener.ProfitCalculationRequest;
import demo.product.application.ports.output.ObservationRepository;
import demo.product.application.ports.output.ProductMemberOutbox;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

final class ProductProfitCalculationRequestHelperTest {
    private final ObservationRepository observations = mock(ObservationRepository.class);
    private final ProductDomainService domain = mock(ProductDomainService.class);
    private final ProductMemberOutbox outbox = mock(ProductMemberOutbox.class);
    private final ProductProfitCalculationRequestHelper helper =
            new ProductProfitCalculationRequestHelper(observations, domain, outbox, new DirectProductTransaction());
    private final Money price = new Money(BigDecimal.TEN);
    private final ProfitCalculationRequest request = new ProfitCalculationRequest(
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new MemberId(UUID.randomUUID()),
            new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
            new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), price, price, 0);

    @Test
    void reportsMissingObservationAsBusinessFailure() {
        helper.calculateProfit(request, MembershipGrade.LEVEL_0);
        verify(outbox).saveProfitResponse(argThat(response -> response.status() == ProfitCalculationStatus.FAILED
                && response.profit().isEmpty() && !response.failures().isEmpty()
                && response.sagaId().equals(request.sagaId())));
        verifyNoInteractions(domain);
    }

    @Test
    void refusesContradictoryObservationBeforePublishingOrReplayingAnOutcome() {
        final Instant now = Instant.EPOCH;
        for (final Observation contradictory : java.util.List.of(
                new Observation(request.buyingObservationId(), new ProductId(UUID.randomUUID()),
                        price, now, now.plusSeconds(60), now, 0, Optional.empty()),
                new Observation(request.buyingObservationId(), request.buyingProductId(),
                        new Money(BigDecimal.ONE), now, now.plusSeconds(60), now, 0, Optional.empty()))) {
            when(observations.findById(request.buyingObservationId())).thenReturn(Optional.of(contradictory));
            assertThrows(QuoteReferenceMismatchException.class, () -> helper.calculateProfit(request, MembershipGrade.LEVEL_0));
        }
        verifyNoInteractions(domain, outbox);
    }
}
