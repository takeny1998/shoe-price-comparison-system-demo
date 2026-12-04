package demo.shoes.adapters;

import demo.shoes.catalog.application.port.CatalogInput;
import demo.shoes.catalog.domain.ListingBinding.Key;
import demo.shoes.opportunity.application.port.OpportunityCommands;
import demo.shoes.opportunity.application.port.OpportunityCommands.ReleaseDraft;
import demo.shoes.opportunity.domain.MarketQuote;
import demo.shoes.product.application.port.ObservationInput;
import demo.shoes.product.domain.Observation.TradeSide;
import demo.shoes.integration.application.OutboxRecord;
import demo.shoes.integration.application.port.PublicationOutput;
import demo.shoes.integration.application.port.PublicationOutput.*;
import demo.shoes.integration.domain.PublicationJob;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** Conversion adapter: only this runner adapter understands multiple BC contracts. */
public final class PublicationLinks implements CatalogLookup, ObservationLookup, MarketState, ReleaseCommit {
    private final CatalogInput catalog;
    private final ObservationInput observations;
    private final OpportunityCommands opportunity;
    private final MemoryStore store;
    private final Map<String, OpportunityCommands.Change> changes = new HashMap<>();
    private final Map<String, ReleaseDraft> drafts = new HashMap<>();

    public PublicationLinks(CatalogInput catalog, ObservationInput observations,
                            OpportunityCommands opportunity, MemoryStore store) {
        this.catalog = catalog;
        this.observations = observations;
        this.opportunity = opportunity;
        this.store = store;
    }

    private static demo.shoes.product.domain.Observation.Listing productListing(Listing ref) {
        return new demo.shoes.product.domain.Observation.Listing(
                ref.market(), ref.listing(), ref.variant(),
                ref.side() == PublicationOutput.Side.BUY ? TradeSide.BUY : TradeSide.SELL);
    }

    @Override
    public Optional<Mapping> lookup(Listing listing) {
        return catalog.findBinding(new Key(listing.market(), listing.listing(), listing.variant()))
                .map(mapping -> new Mapping(new Scope(mapping.target().item(), mapping.target().variant()),
                        mapping.revision()));
    }

    private Observed toObserved(ObservationInput.Recorded record) {
        var listed = record.listing();
        return new Observed(record.observationId(),
                new Listing(listed.market(), listed.listing(), listed.variant(),
                        listed.side() == TradeSide.BUY ? PublicationOutput.Side.BUY : PublicationOutput.Side.SELL),
                record.amount(), record.currency(), record.observedAt(),
                observations.authority(record.observationId()).revision());
    }

    @Override
    public Optional<Observed> observation(String observationId) {
        return observations.findById(observationId).map(this::toObserved);
    }

    @Override
    public Optional<Observed> currentObservation(Listing listing) {
        return observations.current(productListing(listing)).map(this::toObserved);
    }

    @Override
    public boolean isCurrent(String observationId, long revision) {
        return observations.approve(observationId, revision) == ObservationInput.ApprovalDecision.APPROVED;
    }

    @Override
    public Change stage(Stage request) {
        var slot = request.slot();
        var opportunitySlot = new MarketQuote.Slot(
                new MarketQuote.Scope(slot.scope().item(), slot.scope().variant()),
                slot.market(), slot.side() == PublicationOutput.Side.BUY
                        ? MarketQuote.Side.BUY : MarketQuote.Side.SELL);
        var original = opportunity.stageMarketPrice(new OpportunityCommands.Stage(opportunitySlot,
                request.amount(), request.currency(), request.observationId(), request.observedAt(),
                request.publicationId()));
        String token = UUID.randomUUID().toString();
        changes.put(token, original);
        return new Change(token, slot);
    }

    @Override
    public boolean restore(Change change) {
        return opportunity.restoreIfOwned(changes.get(change.token()));
    }

    @Override
    public Optional<Draft> prepareRelease(Change change, Predicate<String> stillMappedToScope) {
        var pending = opportunity.prepareRelease(changes.get(change.token()), stillMappedToScope);
        return pending.map(draft -> {
            String token = UUID.randomUUID().toString();
            drafts.put(token, draft);
            return new Draft(token, change.slot().scope(), draft.atRelease().candidate().isPresent());
        });
    }

    @Override
    public boolean commit(PublicationJob released, Draft draft, Optional<OutboxRecord> message) {
        return store.commit(released, drafts.get(draft.token()), message);
    }
}
