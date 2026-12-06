package demo.catalog.dataaccess;

import demo.catalog.application.ports.output.repository.CatalogEntryRepository;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.application.ports.output.transaction.CatalogTransaction;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class MemoryCatalogEntryRepository implements CatalogEntryRepository, CatalogBindingReferenceRepository, ProductOutboxRepository, CatalogTransaction {
    private final CatalogEntryDataAccessMapper mapper = new CatalogEntryDataAccessMapper();
    private State state = new State(Map.of(), Map.of(), Map.of());

    @Override
    public synchronized <T> T execute(final Supplier<T> operation) {
        final State previous = state;
        boolean committed = false;
        try {
            final T result = operation.get();
            committed = true;
            return result;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    @Override
    public synchronized Optional<CatalogEntry> findById(final CatalogEntryId id) {
        return Optional.ofNullable(state.entries().get(id)).map(mapper::toDomain);
    }

    @Override
    public synchronized List<CatalogEntry> findByBindings(final List<BindingText> candidates) {
        final Set<BindingText> texts = Set.copyOf(candidates);
        return state.entries().values().stream()
                .filter(entry -> entry.bindings().stream().anyMatch(binding -> texts.contains(binding.text())))
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void save(final CatalogEntry entry) {
        saveAll(List.of(entry));
    }

    @Override
    public synchronized void saveAll(final List<CatalogEntry> changed) {
        final Map<CatalogEntryId, CatalogEntrySnapshot> entries = new HashMap<>(state.entries());
        for (final CatalogEntry entry : changed) {
            entries.put(entry.id(), mapper.toSnapshot(entry));
        }
        state = new State(Map.copyOf(entries), state.references(), state.pending());
    }

    @Override
    public synchronized List<BindingReference> findByBindingIds(final List<CatalogBindingId> bindingIds) {
        final Set<CatalogBindingId> moved = Set.copyOf(bindingIds);
        return state.references().values().stream().filter(reference -> moved.contains(reference.bindingId())).toList();
    }

    @Override
    public synchronized void saveReference(final BindingReference reference) {
        final Map<ObservationId, BindingReference> references = new HashMap<>(state.references());
        references.put(reference.observationId(), reference);
        state = new State(state.entries(), Map.copyOf(references), state.pending());
    }

    @Override
    public synchronized void saveInterpretation(final InterpretationRequest request) {
        final Map<UUID, InterpretationRequest> pending = new LinkedHashMap<>(state.pending());
        pending.put(request.messageId(), request);
        state = new State(state.entries(), state.references(), Collections.unmodifiableMap(pending));
    }

    @Override
    public synchronized List<InterpretationRequest> pendingInterpretations() {
        return List.copyOf(state.pending().values());
    }

    @Override
    public synchronized void markInterpretationPublished(final UUID messageId) {
        final Map<UUID, InterpretationRequest> pending = new LinkedHashMap<>(state.pending());
        pending.remove(messageId);
        state = new State(state.entries(), state.references(), Collections.unmodifiableMap(pending));
    }

    private record State(Map<CatalogEntryId, CatalogEntrySnapshot> entries,
                         Map<ObservationId, BindingReference> references,
                         Map<UUID, InterpretationRequest> pending) {}
}
