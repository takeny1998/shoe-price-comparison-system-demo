package demo.opportunity.domain;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Contribution.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ContributionDomainServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-05T02:00:00Z");
    private final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
    private final ProductMarketId buyingMarket = new ProductMarketId("BUY-A", "001");
    private final ContributionDomainService domain = new ContributionDomainServiceImpl(
            Clock.fixed(NOW, ZoneOffset.UTC), new OpportunityDomainServiceImpl());

    @Test
    void staleContributionAndLateCompensationDoNotOverwriteNewerMarketState() {
        final Contribution first = contribution(buyingMarket, entry, false, 10, NOW.minusSeconds(10), NOW.plusSeconds(60));
        final Opportunity current = domain.createContribution(first, List.of()).changed().getFirst();
        final Contribution second = contribution(buyingMarket, entry, false, 11, NOW, NOW.plusSeconds(60));
        domain.createContribution(second, List.of(current));
        assertEquals(first.observationId(), second.histories().getFirst().previous().observationId());

        final Contribution stale = contribution(buyingMarket, entry, false, 12, NOW.minusSeconds(1), NOW.plusSeconds(60));
        assertEquals(ContributionStatus.FAILED, domain.createContribution(stale, List.of(current)).contribution().status());
        assertTrue(domain.cancelContribution(first, List.of(current), Map.of()).changed().isEmpty());
        assertEquals(second.observationId(), current.state().observationId());
        assertTrue(domain.cancelContribution(first, List.of(current), Map.of()).changed().isEmpty());
    }

    @Test
    void undoingCurrentContributionRestoresItsEarlierActiveState() {
        final Contribution first = contribution(buyingMarket, entry, false, 10, NOW.minusSeconds(1), NOW.plusSeconds(60));
        final Opportunity current = domain.createContribution(first, List.of()).changed().getFirst();
        final Contribution second = contribution(buyingMarket, entry, false, 11, NOW, NOW.plusSeconds(60));
        domain.createContribution(second, List.of(current));
        domain.cancelContribution(second, List.of(current), Map.of(first.integrationId(), first.status()));
        assertTrue(current.isActive());
        assertEquals(first.observationId(), current.state().observationId());
        assertEquals(first.line().buyingPrice(), current.state().buyingPrice());
    }

    @Test
    void cancellingSuccessiveContributionsDoesNotResurrectCancelledPredecessor() {
        final Contribution first = contribution(buyingMarket, entry, false, 10, NOW.minusSeconds(1), NOW.plusSeconds(60));
        final Opportunity current = domain.createContribution(first, List.of()).changed().getFirst();
        final Contribution second = contribution(buyingMarket, entry, false, 11, NOW, NOW.plusSeconds(60));
        domain.createContribution(second, List.of(current));

        domain.cancelContribution(first, List.of(current), Map.of());
        assertEquals(second.observationId(), current.state().observationId());
        assertTrue(current.isActive());

        domain.cancelContribution(second, List.of(current), Map.of(first.integrationId(), first.status()));
        assertEquals(ContributionStatus.CANCELLED, first.status());
        assertEquals(ContributionStatus.CANCELLED, second.status());
        assertFalse(current.isActive());
        assertEquals(second.observationId(), current.state().observationId());
        assertEquals(NOW, current.state().invalidatedAt());
        assertTrue(domain.cancelContribution(second, List.of(current), Map.of(first.integrationId(), first.status())).changed().isEmpty());
    }

    @Test
    void releaseComparesCurrentMarketsAndIgnoresExpiredAndUnrelatedObservations() {
        final Contribution selling = contribution(new ProductMarketId("SELL-B", "001"), entry, true, 18,
                NOW, NOW.plusSeconds(60));
        final Contribution buying = contribution(buyingMarket, entry, false, 10, NOW, NOW.plusSeconds(60));
        final Contribution expired = contribution(new ProductMarketId("BUY-C", "001"), entry, false, 3, NOW, NOW);
        final Contribution unrelated = contribution(new ProductMarketId("BUY-D", "002"),
                new CatalogEntryId(UUID.randomUUID()), false, 5, NOW, NOW.plusSeconds(60));
        final List<Opportunity> market = List.of(
                domain.createContribution(selling, List.of()).changed().getFirst(),
                domain.createContribution(buying, List.of()).changed().getFirst(),
                domain.createContribution(expired, List.of()).changed().getFirst(),
                domain.createContribution(unrelated, List.of()).changed().getFirst());
        final ContributionReleasedEvent released = domain.releaseProfits(selling, List.of(entry), market);
        assertEquals(1, released.profits().size());
        assertEquals(new Money(BigDecimal.valueOf(8)), released.profits().getFirst().amount());
        assertEquals(buying.productId(), released.profits().getFirst().buyingProductId());
        assertFalse(domain.canReleaseProfits(selling));
        assertThrows(IllegalStateException.class, () -> domain.cancelContribution(selling, market, Map.of()));
    }

    private Contribution contribution(final ProductMarketId market, final CatalogEntryId catalogEntry,
                                      final boolean selling, final long price, final Instant time, final Instant expiry) {
        final Money money = new Money(BigDecimal.valueOf(price));
        final ProductId productId = new ProductId(UUID.randomUUID());
        final ContributionLine line = new ContributionLine(productId, catalogEntry, selling ? money : null, selling ? null : money, time, expiry);
        return new Contribution(null, new IntegrationId(UUID.randomUUID()), productId,
                new ObservationId(UUID.randomUUID()), 1, market, time, time, expiry, line, List.of(), null, null, null);
    }
}
