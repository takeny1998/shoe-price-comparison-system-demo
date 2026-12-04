package demo.shoes.adapters;

import demo.shoes.opportunity.application.OpportunityService;
import demo.shoes.opportunity.application.port.OpportunityCommands.Stage;
import demo.shoes.opportunity.domain.OpportunitySnapshot.Status;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;
import demo.shoes.opportunity.domain.MarketQuote.Side;
import demo.shoes.product.application.ObservationService;
import demo.shoes.product.application.port.ObservationInput.Input;
import demo.shoes.product.domain.Observation.Listing;
import demo.shoes.product.domain.Observation.TradeSide;
import demo.shoes.integration.application.OutboxRecord;
import demo.shoes.integration.domain.PublicationJob;
import demo.shoes.integration.domain.PublicationJob.Key;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpportunityQueryTest {
    @Test
    void excludesExpiredQuotesAtTheBoundaryAndPreservesRawObservations() {
        var at = Instant.parse("2026-01-01T00:00:00Z");
        var clock = new DemoClock(at.plusSeconds(2));
        var store = new MemoryStore();
        var observations = new ObservationService(store, new MemoryMessaging());
        var lifetime = Duration.ofHours(24);
        var opportunity = new OpportunityService(store, clock.withZone(ZoneOffset.UTC), lifetime);
        var scope = new Scope("ITEM-1", "270");

        for (var input : List.of(
                new Input("USD-EXPIRING", new Listing("MARKET_C", "C-1001", "270", TradeSide.BUY), 100,
                        Currency.getInstance("USD"), at, 1),
                new Input("KRW-NEXT", new Listing("MARKET_A", "A-1001", "270", TradeSide.BUY), 129000,
                        Currency.getInstance("KRW"), at.plusSeconds(1), 1),
                new Input("KRW-LAST", new Listing("MARKET_B", "B-2002", "270", TradeSide.SELL), 135000,
                        Currency.getInstance("KRW"), at.plusSeconds(2), 1))) {
            var recorded = observations.record(input);
            var key = new Key(recorded.observationId(), 1);
            var change = opportunity.stageMarketPrice(new Stage(new Slot(scope, input.listing().market(),
                    input.listing().side() == TradeSide.BUY ? Side.BUY : Side.SELL),
                    input.amount(), input.currency(), recorded.observationId(), input.observedAt(), key.id()));
            var draft = opportunity.prepareRelease(change, observationId -> true).orElseThrow();
            var job = PublicationJob.start(key).contribute().approveAgainst(key).orElseThrow().release();
            store.commit(job, draft, draft.atRelease().candidate().isPresent()
                    ? java.util.Optional.of(OutboxRecord.pending(key)) : java.util.Optional.empty());
        }
        var originalSnapshot = store.findPublished(scope).orElseThrow();

        clock.moveTo(at.plus(lifetime).minusNanos(1));
        var mixed = opportunity.findOpportunity(scope).evaluation();
        assertEquals(Status.MIXED_CURRENCY, mixed.status());
        assertTrue(mixed.candidate().isEmpty());

        clock.moveTo(at.plus(lifetime));
        var comparable = opportunity.findOpportunity(scope).evaluation();
        assertEquals(Status.CANDIDATE, comparable.status());
        assertEquals(6000L, comparable.candidate().orElseThrow().grossDifference());

        clock.moveTo(at.plus(lifetime).plusSeconds(1));
        var expired = opportunity.findOpportunity(scope);
        assertTrue(expired.released());
        assertEquals(Status.MISSING_MARKET_SIDE, expired.evaluation().status());
        assertEquals(List.of("OBS-KRW-LAST"), expired.evaluation().prices().stream()
                .map(price -> price.observationId()).toList());
        assertEquals(originalSnapshot, store.findPublished(scope).orElseThrow());
        assertEquals(at, observations.findById("OBS-USD-EXPIRING").orElseThrow().observedAt());
    }
}
