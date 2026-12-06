package demo.product.application;

import demo.product.application.helper.ProductApprovalRequestHelper;
import demo.product.application.helper.ProductProfitCalculationRequestHelper;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.domain.ProductDomainService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ProductInputContractTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }

    @Test
    void rejectsZeroBeforeAnObservationCanEnterTheLifecycle() {
        final Instant observedAt = Instant.parse("2026-12-05T01:00:00Z");
        final ProductRepository products = mock(ProductRepository.class);
        final ObservationRepository observations = mock(ObservationRepository.class);
        final ProductApplicationServiceImpl application = new ProductApplicationServiceImpl(products, observations,
                mock(ProductDomainService.class), new ProductDataMapper(), VALIDATION.getValidator(), new DirectProductTransaction());
        final CollectionCommand invalid = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()),
                new ProductMarketId("BUY-A", "001"), TradeType.BUYING,
                new Money(BigDecimal.ZERO), observedAt, observedAt.plusSeconds(60));
        assertThrows(ConstraintViolationException.class, () -> application.collect(invalid));
        verifyNoInteractions(products, observations);
    }

    @Test
    void convertsTransportGradesAtTheApplicationBoundary() {
        final ProductProfitCalculationRequestHelper profit = mock(ProductProfitCalculationRequestHelper.class);
        final ProductMessageListenerImpl listener = new ProductMessageListenerImpl(mock(ProductApprovalRequestHelper.class),
                profit, mock(ResolutionMessageListenerImpl.class), VALIDATION.getValidator());
        assertThrows(ConstraintViolationException.class, () -> listener.calculateProfit(quote(3)));
        verifyNoInteractions(profit);
        final ProfitCalculationRequest request = quote(2);
        listener.calculateProfit(request);
        verify(profit).calculateProfit(request, MembershipGrade.LEVEL_2);
    }

    private ProfitCalculationRequest quote(final int grade) {
        final Money price = new Money(BigDecimal.TEN);
        return new ProfitCalculationRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new MemberId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), price, price, grade);
    }
}
