package demo.shoes.adapters;

import demo.shoes.catalog.application.port.BindingRepository;
import demo.shoes.member.application.port.RecipientRepository;
import demo.shoes.member.domain.RecipientTask;
import demo.shoes.catalog.domain.ListingBinding;
import demo.shoes.opportunity.application.port.OpportunityCommands.ReleaseDraft;
import demo.shoes.opportunity.application.port.OpportunityRepository;
import demo.shoes.opportunity.domain.MarketQuote;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;
import demo.shoes.product.application.port.ObservationRepository;
import demo.shoes.product.domain.Observation;
import demo.shoes.product.domain.ObservationInterpretation;
import demo.shoes.product.domain.Observation.Listing;
import demo.shoes.integration.application.OutboxRecord;
import demo.shoes.integration.application.port.PublicationOutput.Jobs;
import demo.shoes.integration.application.port.PublicationOutput.Outbox;
import demo.shoes.integration.application.port.PublicationOutput.Progress;
import demo.shoes.integration.domain.PublicationJob;
import demo.shoes.integration.domain.PublicationJob.Key;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public final class MemoryStore implements BindingRepository, ObservationRepository, OpportunityRepository,
        Jobs, Outbox, RecipientRepository {
    private final Map<ListingBinding.Key, ListingBinding> bindings = new ConcurrentHashMap<>();
    private final Map<String, Observation> observations = new HashMap<>();
    private final Map<String, ObservationInterpretation> interpretations = new HashMap<>();
    private final Map<Listing, Observation> currentObservations = new HashMap<>();
    private final Map<Slot, MarketQuote> marketQuotes = new HashMap<>();
    private ReleaseState state = new ReleaseState(new HashMap<>(), new HashMap<>(), new LinkedHashMap<>(), new HashMap<>());
    private boolean failNextCommit;
    private final Map<String, RecipientTask> recipientTasks = new LinkedHashMap<>();

    private record ReleaseState(Map<Key, Progress> jobs, Map<Scope, ReleaseDraft> views,
                                Map<Key, OutboxRecord> messages, Map<Slot, MarketQuote> stableQuotes) {}

    @Override
    public Optional<RecipientTask> find(String publicationId, String recipientId) {
        return Optional.ofNullable(recipientTasks.get(publicationId + "@" + recipientId));
    }

    @Override
    public void save(RecipientTask task) {
        recipientTasks.put(task.publicationId() + "@" + task.recipientId(), task);
    }

    @Override
    public Optional<ListingBinding> find(ListingBinding.Key key) {
        return Optional.ofNullable(bindings.get(key));
    }

    @Override
    public ListingBinding update(ListingBinding.Key key, Function<Optional<ListingBinding>, ListingBinding> rule) {
        return bindings.compute(key, (listing, current) -> rule.apply(Optional.ofNullable(current)));
    }

    @Override
    public Optional<Observation> findById(String observationId) {
        return Optional.ofNullable(observations.get(observationId));
    }

    @Override
    public Optional<Observation> current(Listing listing) {
        return Optional.ofNullable(currentObservations.get(listing));
    }

    @Override
    public void append(Observation observation, boolean selectAsCurrent) {
        observations.put(observation.id(), observation);
        interpretations.put(observation.id(), ObservationInterpretation.initial());
        if (selectAsCurrent) {
            currentObservations.put(observation.listing(), observation);
        }
    }

    @Override
    public ObservationInterpretation interpretation(String observationId) {
        var interpreted = interpretations.get(observationId);
        if (interpreted == null) throw new IllegalArgumentException("등록되지 않은 관측입니다.");
        return interpreted;
    }

    @Override
    public void updateInterpretation(String observationId, ObservationInterpretation interpretation) {
        interpretations.put(observationId, interpretation);
    }

    @Override
    public Optional<MarketQuote> findMarketQuote(Slot slot) {
        return Optional.ofNullable(marketQuotes.get(slot));
    }

    @Override
    public List<MarketQuote> currentForScope(Scope scope) {
        return marketQuotes.values().stream().filter(quote -> quote.price().slot().scope().equals(scope))
                .sorted(java.util.Comparator.comparing(quote -> quote.price().slot().market()))
                .toList();
    }

    @Override
    public Optional<MarketQuote> findStableMarketQuote(Slot slot) {
        return Optional.ofNullable(state.stableQuotes().get(slot));
    }

    @Override
    public void saveMarketQuote(MarketQuote quote) {
        marketQuotes.put(quote.price().slot(), quote);
    }

    @Override
    public void removeMarketQuote(Slot slot) {
        marketQuotes.remove(slot);
    }

    @Override
    public Optional<ReleaseDraft> findPublished(Scope scope) {
        return Optional.ofNullable(state.views().get(scope));
    }

    @Override
    public Optional<Progress> findJob(Key key) {
        return Optional.ofNullable(state.jobs().get(key));
    }

    @Override
    public void saveJob(Progress progress) {
        state.jobs().put(progress.job().key(), progress);
    }

    public void failNextReleaseBeforeCommit() {
        failNextCommit = true;
    }

    public boolean commit(PublicationJob released, ReleaseDraft draft, Optional<OutboxRecord> message) {
        var next = new ReleaseState(new HashMap<>(state.jobs()), new HashMap<>(state.views()),
                new LinkedHashMap<>(state.messages()), new HashMap<>(state.stableQuotes()));
        next.jobs().put(released.key(), new Progress(released, Optional.empty()));
        next.views().put(draft.scope(), draft);
        var stable = marketQuotes.get(draft.changedSlot());
        if (stable != null && stable.updatedByPublicationId().equals(released.key().id())) {
            next.stableQuotes().put(draft.changedSlot(), stable);
        }
        message.ifPresent(record -> next.messages().put(record.publication(), record));
        if (failNextCommit) {
            failNextCommit = false;
            return false;
        }
        state = next;
        return true;
    }

    @Override
    public Optional<OutboxRecord> findMessage(Key key) {
        return Optional.ofNullable(state.messages().get(key));
    }

    @Override
    public List<OutboxRecord> pending() {
        return state.messages().values().stream().filter(message -> message.status() == OutboxRecord.Status.PENDING)
                .toList();
    }

    @Override
    public void saveAttempt(OutboxRecord message) {
        state.messages().put(message.publication(), message);
    }
}
