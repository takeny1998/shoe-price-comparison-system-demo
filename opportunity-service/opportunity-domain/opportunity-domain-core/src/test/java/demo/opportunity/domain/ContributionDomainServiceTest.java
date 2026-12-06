package demo.opportunity.domain;

import demo.opportunity.domain.exception.OpportunityDomainException;
import java.util.Optional;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.event.ContributionFailedEvent;
import demo.opportunity.domain.entity.Contribution.Draft;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.common.domain.valueobject.ContributionStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ContributionDomainServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-05T02:00:00Z");
    private final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
    private final ProductMarketId buyingMarket = new ProductMarketId("BUY-A", "001");
    private final ContributionDomainService domain = new ContributionDomainServiceImpl(
            Clock.fixed(NOW, ZoneOffset.UTC), new OpportunityDomainServiceImpl());

    private ContributionEvent createContribution(final Draft draft, final List<Opportunity> current) {
        final List<Opportunity> candidates = new ArrayList<>(current);
        if (candidates.stream().noneMatch(opportunity -> opportunity.marketId().equals(draft.marketId())
                && opportunity.entryId().equals(draft.line().catalogEntryId()))) {
            candidates.add(Opportunity.create(draft.marketId(), draft.line().catalogEntryId()));
        }
        return domain.createContribution(draft, candidates);
    }

    @Test
    void staleContributionAndLateCompensationDoNotOverwriteNewerMarketState() {
        final ContributionEvent created = createContribution(
                contribution(buyingMarket, entry, false, 10, NOW.minusSeconds(10), NOW.plusSeconds(60)), List.of());
        final Contribution first = created.contribution();
        final Opportunity current = created.changed().getFirst();
        final Contribution second = createContribution(
                contribution(buyingMarket, entry, false, 11, NOW, NOW.plusSeconds(60)), List.of(current)).contribution();
        assertEquals(first.observationId(), second.histories().getFirst().previous().orElseThrow().observationId());

        final Draft stale = contribution(buyingMarket, entry, false, 12, NOW.minusSeconds(1), NOW.plusSeconds(60));
        final ContributionFailedEvent failure = assertInstanceOf(ContributionFailedEvent.class,
                createContribution(stale, List.of(current)));
        final Contribution rejected = failure.contribution();
        assertEquals(ContributionStatus.FAILED, rejected.status());
        final ContributionEvent cancelled = domain.cancelContribution(rejected, List.of(current), Map.of());
        assertEquals(ContributionStatus.CANCELLED, cancelled.contribution().status());
        assertTrue(cancelled.changed().isEmpty());
        assertEquals(second.integrationId(), current.state().orElseThrow().integrationId());
        assertTrue(domain.cancelContribution(first, List.of(current), Map.of()).changed().isEmpty());
        assertEquals(second.observationId(), current.state().orElseThrow().observationId());
        assertTrue(domain.cancelContribution(first, List.of(current), Map.of()).changed().isEmpty());
    }

    @Test
    void contributionIgnoresOtherMarketsForCurrentnessAndApplication() {
        final ProductMarketId otherMarket = new ProductMarketId("BUY-B", "001");
        final ContributionEvent other = createContribution(
                contribution(otherMarket, entry, false, 10, NOW, NOW.plusSeconds(60)), List.of());
        final Opportunity untouched = other.changed().getFirst();
        final ContributionEvent applied = createContribution(
                contribution(buyingMarket, entry, false, 11, NOW.minusSeconds(1), NOW.plusSeconds(60)), List.of(untouched));

        assertEquals(ContributionStatus.COMPLETED, applied.contribution().status());
        assertEquals(1, applied.changed().size());
        assertEquals(buyingMarket, applied.changed().getFirst().marketId());
        assertEquals(other.contribution().integrationId(), untouched.state().orElseThrow().integrationId());
        assertTrue(untouched.isActive());
    }

    @Test
    void undoingCurrentContributionRestoresItsEarlierActiveState() {
        final ContributionEvent created = createContribution(
                contribution(buyingMarket, entry, false, 10, NOW.minusSeconds(1), NOW.plusSeconds(60)), List.of());
        final Contribution first = created.contribution();
        final Opportunity current = created.changed().getFirst();
        final Contribution second = createContribution(
                contribution(buyingMarket, entry, false, 11, NOW, NOW.plusSeconds(60)), List.of(current)).contribution();
        domain.cancelContribution(second, List.of(current), Map.of(first.integrationId(), first.status()));
        assertTrue(current.isActive());
        assertEquals(first.observationId(), current.state().orElseThrow().observationId());
        assertEquals(first.line().buyingPrice(), current.state().orElseThrow().buyingPrice());
    }

    @Test
    void cancellingSuccessiveContributionsDoesNotResurrectCancelledPredecessor() {
        final ContributionEvent created = createContribution(
                contribution(buyingMarket, entry, false, 10, NOW.minusSeconds(1), NOW.plusSeconds(60)), List.of());
        final Contribution first = created.contribution();
        final Opportunity current = created.changed().getFirst();
        final Contribution second = createContribution(
                contribution(buyingMarket, entry, false, 11, NOW, NOW.plusSeconds(60)), List.of(current)).contribution();

        domain.cancelContribution(first, List.of(current), Map.of());
        assertEquals(second.observationId(), current.state().orElseThrow().observationId());
        assertTrue(current.isActive());

        domain.cancelContribution(second, List.of(current), Map.of(first.integrationId(), first.status()));
        assertEquals(ContributionStatus.CANCELLED, first.status());
        assertEquals(ContributionStatus.CANCELLED, second.status());
        assertFalse(current.isActive());
        assertEquals(second.observationId(), current.state().orElseThrow().observationId());
        assertEquals(NOW, current.state().orElseThrow().invalidatedAt().orElseThrow());
        assertTrue(domain.cancelContribution(second, List.of(current), Map.of(first.integrationId(), first.status())).changed().isEmpty());
    }

    @Test
    void releaseComparesCurrentMarketsAndIgnoresExpiredAndUnrelatedObservations() {
        final Draft selling = contribution(new ProductMarketId("SELL-B", "001"), entry, true, 18,
                NOW, NOW.plusSeconds(60));
        final Draft buying = contribution(buyingMarket, entry, false, 10, NOW, NOW.plusSeconds(60));
        final Draft expired = contribution(new ProductMarketId("BUY-C", "001"), entry, false, 3, NOW, NOW);
        final Draft unrelated = contribution(new ProductMarketId("BUY-D", "002"),
                new CatalogEntryId(UUID.randomUUID()), false, 5, NOW, NOW.plusSeconds(60));
        final ContributionEvent sold = createContribution(selling, List.of());
        final List<Opportunity> market = List.of(
                sold.changed().getFirst(),
                createContribution(buying, List.of()).changed().getFirst(),
                createContribution(expired, List.of()).changed().getFirst(),
                createContribution(unrelated, List.of()).changed().getFirst());
        final ContributionReleasedEvent released = domain.releaseProfits(sold.contribution(), List.of(entry), market);
        assertEquals(1, released.profits().size());
        assertEquals(new Money(BigDecimal.valueOf(8)), released.profits().getFirst().amount());
        assertEquals(buying.line().productId(), released.profits().getFirst().buyingProductId());
        assertFalse(domain.canReleaseProfits(sold.contribution()));
        assertThrows(OpportunityDomainException.class, () -> domain.cancelContribution(sold.contribution(), market, Map.of()));
    }

    private Draft contribution(final ProductMarketId market, final CatalogEntryId catalogEntry,
                                      final boolean selling, final long price, final Instant time, final Instant expiry) {
        final Money money = new Money(BigDecimal.valueOf(price));
        final ProductId productId = new ProductId(UUID.randomUUID());
        final ContributionLine line = new ContributionLine(productId, catalogEntry, selling ? Optional.of(money) : Optional.empty(),
                selling ? Optional.empty() : Optional.of(money), time, expiry);
        return new Draft(new IntegrationId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()), 1, market, time, line);
    }
}
