package demo.product.application;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.product.application.exception.QuoteReferenceMismatchException;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.outbox.scheduler.member.MemberOutboxHelper;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.application.ports.output.repository.MemberOutboxRepository;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.List;
import demo.product.domain.event.ProfitCalculationEvent;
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
    private final MemberOutboxRepository outbox = mock(MemberOutboxRepository.class);
    private final ProductProfitCalculationRequestHelper helper =
            new ProductProfitCalculationRequestHelper(observations, domain, new MemberOutboxHelper(outbox), new DirectProductTransaction(), new ProductDataMapper());
    private final Money price = new Money(BigDecimal.TEN);
    private final ProfitCalculationRequest request = new ProfitCalculationRequest(
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), new MemberId(UUID.randomUUID()),
            new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
            new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), price, price, 0);

    @Test
    void reportsMissingObservationAsBusinessFailure() {
        final ProfitCalculationEvent failure = ProfitCalculationEvent.builder().profit(Optional.empty())
                .failureMessages(List.of("견적 근거가 되는 관측을 찾을 수 없습니다.")).build();
        when(domain.calculateProfit(Optional.empty(), Optional.empty(), MembershipGrade.LEVEL_0)).thenReturn(failure);
        helper.calculateProfit(request, MembershipGrade.LEVEL_0);
        verify(domain).calculateProfit(Optional.empty(), Optional.empty(), MembershipGrade.LEVEL_0);
        verify(outbox).saveProfitResponse(argThat(response -> response.payload().status() == ProfitCalculationStatus.FAILED
                && response.payload().profit().isEmpty() && !response.payload().failures().isEmpty()
                && response.sagaId().equals(request.sagaId())));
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
