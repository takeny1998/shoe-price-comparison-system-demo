package demo.shoes.runner;

import demo.shoes.adapters.DemoClock;
import demo.shoes.member.application.MemberDeliveryService;
import demo.shoes.member.application.port.MemberInput;
import java.util.List;
import demo.shoes.adapters.MemoryMessaging;
import demo.shoes.adapters.MemoryStore;
import demo.shoes.adapters.PublicationLinks;
import demo.shoes.catalog.application.CatalogService;
import demo.shoes.catalog.application.port.CatalogInput;
import demo.shoes.opportunity.application.OpportunityService;
import demo.shoes.opportunity.application.port.OpportunityQuery;
import demo.shoes.opportunity.application.port.OpportunityQuery.StagingInspection;
import demo.shoes.product.application.ObservationService;
import demo.shoes.product.application.SyntheticQuoteService;
import demo.shoes.product.application.port.SyntheticQuoteInput;
import demo.shoes.member.application.port.MemberQuotes;
import java.util.Map;
import demo.shoes.product.application.port.ObservationInput;
import demo.shoes.integration.application.PublicationService;
import demo.shoes.integration.application.port.PublicationInput;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

record DemoRuntime(CatalogInput catalog, ObservationInput observations, OpportunityQuery opportunity,
                   StagingInspection staging, PublicationInput publication, MemoryMessaging bus, DemoClock clock,
                   MemberInput members, ScenarioQueue queue) {
    static DemoRuntime at(Instant time) {
        return at(time, Map.of("DEMO-RECIPIENT-A", 8500L, "DEMO-RECIPIENT-B", 8500L),
                Map.of("DEMO-RECIPIENT-A", 5000L, "DEMO-RECIPIENT-B", 5000L));
    }

    static DemoRuntime personalizationAt(Instant time) {
        return at(time, Map.of("DEMO-RECIPIENT-A", 8500L, "DEMO-RECIPIENT-B", 2500L),
                Map.of("DEMO-RECIPIENT-A", 5000L, "DEMO-RECIPIENT-B", 5000L));
    }

    private static DemoRuntime at(Instant time, Map<String, Long> amounts,
                                   Map<String, Long> thresholds) {
        var clock = new DemoClock(time);
        var store = new MemoryStore();
        SyntheticQuoteInput productQuotes = new SyntheticQuoteService(request -> {
            var quote = amounts.get(request.recipientId());
            return quote == null
                    ? new SyntheticQuoteInput.Result(SyntheticQuoteInput.Status.FAILED, 0L)
                    : new SyntheticQuoteInput.Result(SyntheticQuoteInput.Status.AVAILABLE, quote);
        });
        MemberQuotes memberQuotes = (publicationId, recipientId) -> {
            var quote = productQuotes.request(new SyntheticQuoteInput.Request(publicationId, recipientId));
            return new MemberQuotes.Quote(quote.status() == SyntheticQuoteInput.Status.AVAILABLE,
                    quote.difference());
        };
        var members = new MemberDeliveryService(store, List.of("DEMO-RECIPIENT-A", "DEMO-RECIPIENT-B"),
                memberQuotes, thresholds);
        var bus = new MemoryMessaging(members);
        var catalog = new CatalogService(store);
        var observations = new ObservationService(store, bus);
        var opportunity = new OpportunityService(store, clock.withZone(ZoneOffset.UTC), Duration.ofHours(24));
        var links = new PublicationLinks(catalog, observations, opportunity, store);
        var queue = new ScenarioQueue();
        var publication = new PublicationService(store, links, links, links, links, store, bus, queue);
        queue.connect(publication);
        return new DemoRuntime(catalog, observations, opportunity, opportunity, publication, bus, clock, members, queue);
    }
}
