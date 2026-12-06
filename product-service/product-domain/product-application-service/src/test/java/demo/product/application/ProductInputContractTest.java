package demo.product.application;

import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.application.ports.input.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.ProductMessageListener.ProfitCalculationRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ProductInputContractTest {
    @Test
    void rejectsZeroBeforeAnObservationCanEnterTheLifecycle() {
        final Instant observedAt = Instant.parse("2026-12-05T01:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new CollectionCommand(UUID.randomUUID(),
                new ObservationId(UUID.randomUUID()), new ProductMarketId("BUY-A", "001"), TradeType.BUYING,
                new Money(BigDecimal.ZERO), observedAt, observedAt.plusSeconds(60)));
    }

    @Test
    void convertsTransportGradesAtTheApplicationBoundary() {
        assertEquals(MembershipGrade.LEVEL_2, quote(2).grade());
        assertThrows(IllegalArgumentException.class, () -> quote(3));
    }

    private ProfitCalculationRequest quote(final int grade) {
        final Money price = new Money(BigDecimal.TEN);
        return new ProfitCalculationRequest(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                new MemberId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), price, price, grade);
    }
}
