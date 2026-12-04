package demo.shoes.runner;

import demo.shoes.catalog.domain.ListingBinding.Key;
import demo.shoes.catalog.domain.ListingBinding.Target;
import demo.shoes.member.application.MemberDeliveryService;
import demo.shoes.member.application.port.MemberQuotes;
import demo.shoes.member.domain.MemberEligibility.Status;
import demo.shoes.adapters.MemoryStore;
import demo.shoes.integration.domain.PublicationJob;
import demo.shoes.product.application.port.ObservationInput;
import demo.shoes.product.application.port.ObservationInput.Input;
import demo.shoes.product.domain.Observation.Listing;
import demo.shoes.product.domain.Observation.TradeSide;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublishedContractTest {
    private static final Instant TIME = Instant.parse("2026-01-01T00:00:00Z");
    private static final Listing LISTING = new Listing("MARKET_A", "LIST-1", "270", TradeSide.BUY);

    @Test
    void rejectsStaleObservationAndStaleInterpretationIndependently() {
        var demo = DemoRuntime.at(TIME);
        var first = demo.observations().record(new Input("RAW-1", LISTING, 1200,
                Currency.getInstance("KRW"), TIME, 1));
        var firstRaw = demo.observations().findById(first.observationId()).orElseThrow();
        var original = demo.observations().authority(first.observationId());
        var reinterpreted = demo.observations().reinterpret(first.observationId(), "ITEM-A");
        assertEquals(ObservationInput.ApprovalDecision.STALE_REVISION,
                demo.observations().approve(first.observationId(), original.revision()));
        assertEquals(ObservationInput.ApprovalDecision.APPROVED,
                demo.observations().approve(first.observationId(), reinterpreted.revision()));
        assertEquals(reinterpreted,
                demo.observations().reinterpret(first.observationId(), "ITEM-A"));
        demo.observations().record(new Input("RAW-2", LISTING, 1300,
                Currency.getInstance("KRW"), TIME, 2));
        assertEquals(ObservationInput.ApprovalDecision.STALE_OBSERVATION,
                demo.observations().approve(first.observationId(), reinterpreted.revision()));
        assertEquals(firstRaw, demo.observations().findById(first.observationId()).orElseThrow());
    }

    @Test
    void delaysEverySagaStepAndIgnoresDuplicateOrStaleResponses() {
        var demo = DemoRuntime.at(TIME);
        demo.catalog().link(new Key("MARKET_A", "LIST-1", "270"), new Target("ITEM-1", "270"));
        var first = demo.observations().record(new Input("ROUND-1", LISTING, 1200,
                Currency.getInstance("KRW"), TIME, 1));
        var started = demo.publication().start(first.observationId()).orElseThrow();
        assertEquals(PublicationJob.Status.PENDING,
                demo.publication().findRound(started.key()).orElseThrow().status());
        assertEquals(List.of("ContributionRequested"), demo.queue().pendingStages());
        demo.publication().onApproval(started.key());
        assertEquals(PublicationJob.Status.PENDING,
                demo.publication().findRound(started.key()).orElseThrow().status());
        demo.queue().runNext();
        assertEquals(PublicationJob.Status.CONTRIBUTED,
                demo.publication().findRound(started.key()).orElseThrow().status());
        demo.publication().onContribution(started.key());
        assertEquals(List.of("ApprovalRequested"), demo.queue().pendingStages());
        demo.observations().reinterpret(first.observationId(), "CHANGED-INTERPRETATION");
        demo.queue().runNext();
        assertEquals(PublicationJob.Status.COMPENSATING,
                demo.publication().findRound(started.key()).orElseThrow().status());
        assertEquals(List.of("CompensationRequested"), demo.queue().pendingStages());
        demo.queue().runNext();
        assertEquals(PublicationJob.Status.CANCELLED,
                demo.publication().findRound(started.key()).orElseThrow().status());
        demo.publication().onCompensation(started.key());
        demo.publication().onRelease(started.key());
        assertTrue(demo.queue().pendingStages().isEmpty());
    }

    @Test
    void isolatesFailedQuoteFromNormalRejectionAndRecipientDelivery() {
        var requests = new AtomicInteger();
        var store = new MemoryStore();
        MemberQuotes quotes = (publicationId, recipientId) -> {
            requests.incrementAndGet();
            return switch (recipientId) {
                case "A" -> new MemberQuotes.Quote(true, 8500);
                case "B" -> new MemberQuotes.Quote(true, 2500);
                default -> new MemberQuotes.Quote(false, 0);
            };
        };
        var member = new MemberDeliveryService(store, List.of("A", "B", "C"), quotes,
                Map.of("A", 5000L, "B", 5000L, "C", 5000L));
        member.onCandidatePublished("CANDIDATE-1");
        member.onCandidatePublished("CANDIDATE-1");
        assertEquals(3, requests.get());
        assertEquals(Status.ELIGIBLE, member.decision("CANDIDATE-1", "A").orElseThrow());
        assertEquals(Status.BELOW_THRESHOLD, member.decision("CANDIDATE-1", "B").orElseThrow());
        assertEquals(Status.CALCULATION_FAILED, member.decision("CANDIDATE-1", "C").orElseThrow());
        assertTrue(member.find("CANDIDATE-1", "A").isPresent());
        assertFalse(member.find("CANDIDATE-1", "B").isPresent());
        assertFalse(member.find("CANDIDATE-1", "C").isPresent());
    }
}
