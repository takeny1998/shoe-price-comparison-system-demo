package demo.shoes.adapters;

import demo.shoes.catalog.application.CatalogService;
import demo.shoes.catalog.domain.ListingBinding.Key;
import demo.shoes.catalog.domain.ListingBinding.Target;
import demo.shoes.opportunity.application.OpportunityService;
import demo.shoes.opportunity.domain.OpportunitySnapshot.Status;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;
import demo.shoes.opportunity.domain.MarketQuote.Side;
import demo.shoes.product.application.ObservationService;
import demo.shoes.product.application.port.ObservationInput.Input;
import demo.shoes.product.domain.Observation.Listing;
import demo.shoes.product.domain.Observation.TradeSide;
import demo.shoes.integration.application.OutboxRecord;
import demo.shoes.integration.application.PublicationService;
import demo.shoes.integration.application.port.PublicationInput;
import demo.shoes.integration.application.port.PublicationInput.ApprovalResult;
import demo.shoes.integration.application.port.PublicationInput.ReleaseResult;
import demo.shoes.integration.application.port.PublicationInput.Round;
import demo.shoes.integration.domain.PublicationJob;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicationLifecycleTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final Scope ITEM = new Scope("ITEM-1", "270");
    private static final Key A = new Key("MARKET_A", "A-1001", "270");
    private static final Key B = new Key("MARKET_B", "B-2002", "270");

    private final MemoryStore store = new MemoryStore();
    private final MemoryMessaging bus = new MemoryMessaging();
    private final CatalogService catalog = new CatalogService(store);
    private final ObservationService observations = new ObservationService(store, bus);
    private final OpportunityService opportunity =
            new OpportunityService(store, new DemoClock(NOW).withZone(ZoneOffset.UTC), Duration.ofHours(24));
    private final PublicationLinks links = new PublicationLinks(catalog, observations, opportunity, store);
    private final PublicationInput publication = new PublicationService(store, links, links, links, links, store, bus);

    @Test
    void restoresOnlyThePriceStillOwnedByTheRejectedRound() {
        catalog.link(A, new Target(ITEM.item(), ITEM.variant()));
        var old = contribute(A, "OLD", 135000, 1);
        var latest = contribute(A, "LATEST", 130000, 2);
        assertEquals(ApprovalResult.APPROVED, publication.approve(latest.key()));
        assertEquals(ReleaseResult.RELEASED, publication.release(latest.key()));

        assertEquals(ApprovalResult.CANCELLED_SUPERSEDED, publication.approve(old.key()));
        assertEquals(PublicationJob.Status.CANCELLED, publication.findRound(old.key()).orElseThrow().status());
        var slot = new Slot(ITEM, A.market(), Side.BUY);
        var price = opportunity.currentMarketPrice(slot).orElseThrow();
        assertEquals(latest.key().id(), price.publicationId());
        assertEquals(130000L, price.price().amount());
        assertEquals(old.key().observationId(), observations.findById(old.key().observationId()).orElseThrow().observationId());
        assertEquals(latest.key().observationId(),
                observations.current(new Listing(A.market(), A.listing(), A.variant(), TradeSide.BUY)).orElseThrow().observationId());

        var invalidated = contribute(A, "CHANGED-MAPPING", 129000, 3);
        catalog.revise(A, 1, new Target("ITEM-2", "270"));
        assertEquals(ApprovalResult.CANCELLED_RESTORED, publication.approve(invalidated.key()));
        assertEquals(price, opportunity.currentMarketPrice(slot).orElseThrow());
        assertTrue(publication.findOutbox(invalidated.key()).isEmpty());
    }

    @Test
    void publishesAllThreeEffectsTogetherAndRetriesDeliveryWithoutPublishingAgain() {
        var target = new Target(ITEM.item(), ITEM.variant());
        catalog.link(A, target);
        catalog.link(B, target);
        var round = contribute(A, "RELEASE", 135000, 1);
        var unapproved = contribute(B, "WAIT", 160000, 1);
        store.failNextReleaseBeforeCommit();

        assertEquals(ApprovalResult.APPROVED, publication.approve(round.key()));
        assertEquals(PublicationJob.Status.APPROVED,
                publication.findRound(round.key()).orElseThrow().status());
        assertFalse(opportunity.findOpportunity(ITEM).released());
        assertTrue(publication.findOutbox(round.key()).isEmpty());
        assertEquals(ReleaseResult.COMMIT_FAILED, publication.release(round.key()));
        assertEquals(PublicationJob.Status.APPROVED, publication.findRound(round.key()).orElseThrow().status());
        assertFalse(opportunity.findOpportunity(ITEM).released());
        assertTrue(publication.findOutbox(round.key()).isEmpty());

        assertEquals(ReleaseResult.RELEASED, publication.release(round.key()));
        assertEquals(PublicationJob.Status.RELEASED, publication.findRound(round.key()).orElseThrow().status());
        assertEquals(PublicationJob.Status.CONTRIBUTED, publication.findRound(unapproved.key()).orElseThrow().status());
        var released = opportunity.findOpportunity(ITEM);
        assertTrue(released.released());
        assertEquals(Status.CANDIDATE, released.evaluation().status());
        assertEquals(25000L, released.evaluation().candidate().orElseThrow().grossDifference());
        assertEquals(List.of(round.key().observationId(), unapproved.key().observationId()),
                released.evaluation().prices().stream().map(price -> price.observationId()).toList());

        var message = publication.findOutbox(round.key()).orElseThrow();
        assertEquals(OutboxRecord.Status.PENDING, message.status());
        assertEquals(0, message.attempts());
        bus.loseNextAcknowledgmentFor(message.id());

        var first = publication.dispatchPending().getFirst();
        assertEquals(OutboxRecord.Status.PENDING, first.status());
        assertEquals(1, first.attempts());
        assertTrue(first.lastFailure().isPresent());
        assertEquals(PublicationJob.Status.RELEASED, publication.findRound(round.key()).orElseThrow().status());
        assertEquals(released, opportunity.findOpportunity(ITEM));

        bus.observationRecorded(round.key().observationId());
        var repeated = publication.contribute(bus.takeObservation()).orElseThrow();
        assertEquals(round.key(), repeated.key());
        assertEquals(ApprovalResult.ALREADY_HANDLED, publication.approve(repeated.key()));
        var retry = publication.dispatchPending();
        assertEquals(1, retry.size());
        assertEquals(OutboxRecord.Status.SENT, retry.getFirst().status());
        assertEquals(2, retry.getFirst().attempts());
        assertTrue(retry.getFirst().lastFailure().isEmpty());
        assertEquals(List.of(message.id()), bus.acceptedIds());
        assertEquals(released, opportunity.findOpportunity(ITEM));
        assertTrue(publication.dispatchPending().isEmpty());
    }

    @Test
    void excludesAPreviouslyPublishedPriceOnceItsListingIsMappedElsewhere() {
        var target = new Target(ITEM.item(), ITEM.variant());
        catalog.link(A, target);
        catalog.link(B, target);
        var moved = contribute(A, "MOVED", 135000, 1);
        assertEquals(ApprovalResult.APPROVED, publication.approve(moved.key()));
        assertEquals(ReleaseResult.RELEASED, publication.release(moved.key()));
        var beforeMove = contribute(B, "BEFORE-MOVE", 129000, 1);
        assertEquals(ApprovalResult.APPROVED, publication.approve(beforeMove.key()));
        assertEquals(ReleaseResult.RELEASED, publication.release(beforeMove.key()));

        var newTarget = new Target("ITEM-2", "270");
        catalog.revise(A, 1, newTarget);
        var remapped = publication.contribute(moved.key().observationId()).orElseThrow();
        assertEquals(ApprovalResult.APPROVED, publication.approve(remapped.key()));
        assertEquals(ReleaseResult.RELEASED, publication.release(remapped.key()));

        var next = contribute(B, "AFTER-MOVE", 128000, 2);
        assertEquals(ApprovalResult.APPROVED, publication.approve(next.key()));
        assertEquals(ReleaseResult.RELEASED, publication.release(next.key()));
        var originalScope = opportunity.findOpportunity(ITEM).evaluation();
        assertEquals(Status.MISSING_MARKET_SIDE, originalScope.status());
        assertEquals(List.of(next.key().observationId()),
                originalScope.prices().stream().map(price -> price.observationId()).toList());
        assertEquals(List.of(moved.key().observationId()),
                opportunity.findOpportunity(new Scope(newTarget.item(), newTarget.variant())).evaluation().prices().stream()
                        .map(price -> price.observationId()).toList());
    }

    @Test
    void neverPublishesAnOutboxMessageWithoutAnEligibleBuySellPair() {
        catalog.link(A, new Target(ITEM.item(), ITEM.variant()));
        var loneBuyer = contribute(A, "ONLY-BUY", 129000, 1);
        assertEquals(ApprovalResult.APPROVED, publication.approve(loneBuyer.key()));
        assertEquals(ReleaseResult.RELEASED, publication.release(loneBuyer.key()));
        assertEquals(Status.MISSING_MARKET_SIDE,
                opportunity.findOpportunity(ITEM).evaluation().status());
        assertTrue(publication.findOutbox(loneBuyer.key()).isEmpty());
        assertTrue(publication.dispatchPending().isEmpty());
    }

    @Test
    void consecutiveCancellationCannotResurrectAnUnapprovedEarlierRound() {
        catalog.link(A, new Target(ITEM.item(), ITEM.variant()));
        var earlier = contribute(A, "PENDING-OLD", 120000, 1);
        var later = contribute(A, "PENDING-NEW", 130000, 2);
        var slot = new Slot(ITEM, A.market(), Side.BUY);

        assertEquals(ApprovalResult.CANCELLED_SUPERSEDED, publication.approve(earlier.key()));
        assertEquals(later.key().id(), opportunity.currentMarketPrice(slot).orElseThrow().publicationId());

        catalog.revise(A, 1, new Target("ANOTHER-ITEM", "270"));
        assertEquals(ApprovalResult.CANCELLED_RESTORED, publication.approve(later.key()));
        assertTrue(opportunity.currentMarketPrice(slot).isEmpty());
        assertEquals(PublicationJob.Status.CANCELLED,
                publication.findRound(earlier.key()).orElseThrow().status());
        assertEquals(PublicationJob.Status.CANCELLED,
                publication.findRound(later.key()).orElseThrow().status());
    }

    private Round contribute(Key listing, String eventId, long amount, long sequence) {
        observations.record(new Input(eventId, new Listing(listing.market(), listing.listing(), listing.variant(),
                listing.market().equals("MARKET_B") ? TradeSide.SELL : TradeSide.BUY),
                amount, Currency.getInstance("KRW"), NOW, sequence));
        return publication.contribute(bus.takeObservation()).orElseThrow();
    }
}
