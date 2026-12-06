package demo.opportunity.domain;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

final class OpportunityEntityIdentityTest {
    private final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
    private final ProductMarketId selling = new ProductMarketId("SELL-B", "001");
    private final ProductMarketId buying = new ProductMarketId("BUY-A", "001");

    @Test
    void comparesHistoriesByCaptureIdentity() {
        final Opportunity market = Opportunity.create(selling, entry);
        final ContributionId contribution = new ContributionId(UUID.randomUUID());
        final OpportunityHistory captured = OpportunityHistory.capture(market, contribution, Instant.EPOCH);
        final OpportunityHistory restored = new OpportunityHistory(captured.id(), contribution, market.id(),
                selling, entry, captured.previous(), Instant.EPOCH.plusSeconds(1));

        assertEquals(captured, restored);
        assertEquals(captured.hashCode(), restored.hashCode());
        assertNotEquals(captured, OpportunityHistory.capture(market, contribution, Instant.EPOCH));
    }

    @Test
    void comparesProfitsByReleaseIdentity() {
        final ProfitId id = new ProfitId(UUID.randomUUID());
        final Profit released = profit(id, Instant.EPOCH);
        final Profit restored = profit(id, Instant.EPOCH.plusSeconds(1));

        assertEquals(released, restored);
        assertEquals(released.hashCode(), restored.hashCode());
        assertNotEquals(released, profit(new ProfitId(UUID.randomUUID()), Instant.EPOCH));
    }

    private Profit profit(final ProfitId id, final Instant createdAt) {
        return new Profit(id, entry, selling, buying, new ProductId(UUID.randomUUID()), new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), new Money(BigDecimal.ONE), new Money(BigDecimal.valueOf(9)), createdAt);
    }
}
