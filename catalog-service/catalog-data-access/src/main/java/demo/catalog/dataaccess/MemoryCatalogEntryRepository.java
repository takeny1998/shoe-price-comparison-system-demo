package demo.catalog.dataaccess;

import demo.catalog.application.ports.output.CatalogEntryRepository;
import demo.catalog.application.ports.output.CatalogInterpretationStore;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.BindingText;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.ObservationId;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MemoryCatalogEntryRepository implements CatalogEntryRepository, CatalogInterpretationStore {
    private final CatalogEntryDataAccessMapper mapper = new CatalogEntryDataAccessMapper();
    private volatile State state = new State(Map.of(), Map.of(), Map.of());

    @Override
    public Optional<CatalogEntry> findById(final CatalogEntryId id) {
        return Optional.ofNullable(state.entries().get(id)).map(mapper::toDomain);
    }

    @Override
    public List<CatalogEntry> findByBindings(final List<BindingText> candidates) {
        final Set<BindingText> texts = Set.copyOf(candidates);
        return state.entries().values().stream()
                .filter(entry -> entry.bindings().stream().anyMatch(binding -> texts.contains(binding.text())))
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void save(final CatalogEntry entry) {
        saveTransfer(List.of(entry), List.of());
    }

    @Override
    public synchronized void saveTransfer(final List<CatalogEntry> changed, final List<InterpretationRequest> messages) {
        final Map<CatalogEntryId, CatalogEntrySnapshot> entries = new HashMap<>(state.entries());
        for (final CatalogEntry entry : changed) {
            entries.put(entry.id(), mapper.toSnapshot(entry));
        }
        final Map<UUID, InterpretationRequest> pending = new LinkedHashMap<>(state.pending());
        for (final InterpretationRequest message : messages) {
            pending.put(message.messageId(), message);
        }
        state = new State(Map.copyOf(entries), state.references(), Collections.unmodifiableMap(pending));
    }

    @Override
    public List<BindingReference> findByBindingIds(final List<CatalogBindingId> bindingIds) {
        final Set<CatalogBindingId> moved = Set.copyOf(bindingIds);
        return state.references().values().stream().filter(reference -> moved.contains(reference.bindingId())).toList();
    }

    @Override
    public synchronized void rememberAndQueue(final BindingReference reference, final InterpretationRequest request) {
        final Map<ObservationId, BindingReference> references = new HashMap<>(state.references());
        references.put(reference.observationId(), reference);
        final Map<UUID, InterpretationRequest> pending = new LinkedHashMap<>(state.pending());
        pending.put(request.messageId(), request);
        state = new State(state.entries(), Map.copyOf(references), Collections.unmodifiableMap(pending));
    }

    @Override
    public List<InterpretationRequest> pendingInterpretations() {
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
