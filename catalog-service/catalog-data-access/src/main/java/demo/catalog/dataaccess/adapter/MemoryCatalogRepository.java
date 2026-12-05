package demo.catalog.dataaccess.adapter;

import demo.catalog.application.ports.input.CatalogQueryInputPort.BindingView;
import demo.catalog.application.ports.output.message.CatalogOutbox;
import demo.catalog.application.ports.output.message.CatalogOutbox.Destination;
import demo.catalog.application.ports.output.repository.CatalogCommitPort;
import demo.catalog.application.ports.output.repository.CatalogRepository;
import demo.catalog.dataaccess.mapper.CatalogDataAccessMapper;
import demo.catalog.dataaccess.mapper.CatalogDataAccessMapper.EntrySnapshot;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class MemoryCatalogRepository implements CatalogRepository, CatalogCommitPort, CatalogOutbox {
    private record Delivery(BindingChanged payload, Set<Destination> pending) {}

    private record State(Map<UUID, EntrySnapshot> entries, Map<UUID, BindingView> results,
                         Map<UUID, Delivery> outbox) {}

    private final CatalogDataAccessMapper mapper;
    private State state = new State(Map.of(), Map.of(), Map.of());

    public MemoryCatalogRepository(CatalogDataAccessMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<CatalogEntry> findOwners(BindingText text) {
        return state.entries().values().stream()
                .filter(entry -> entry.bindings().stream().anyMatch(binding -> binding.text().equals(text.value())))
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<CatalogEntry> findById(CatalogEntryId id) {
        return Optional.ofNullable(state.entries().get(id.value())).map(mapper::toDomain);
    }

    @Override
    public Optional<BindingView> result(UUID eventId) {
        return Optional.ofNullable(state.results().get(eventId));
    }

    @Override
    public void commit(List<CatalogEntry> entries, Optional<BindingChanged> obligation, UUID eventId, BindingView result) {
        LinkedHashMap<UUID, EntrySnapshot> nextEntries = new LinkedHashMap<>(state.entries());
        for (CatalogEntry entry : entries) {
            EntrySnapshot snapshot = mapper.toSnapshot(entry);
            nextEntries.put(snapshot.id(), snapshot);
        }
        LinkedHashMap<UUID, BindingView> results = new LinkedHashMap<>(state.results());
        results.put(eventId, result);
        LinkedHashMap<UUID, Delivery> outbox = new LinkedHashMap<>(state.outbox());
        obligation.ifPresent(payload -> outbox.put(eventId, new Delivery(payload, payload.sourceId() == null
                ? Set.of(Destination.PRODUCT) : Set.of(Destination.PRODUCT, Destination.OPPORTUNITY))));
        state = new State(Map.copyOf(nextEntries), Map.copyOf(results), Collections.unmodifiableMap(outbox));
    }

    @Override
    public Optional<BindingChanged> next(Destination destination) {
        return state.outbox().values().stream().filter(delivery -> delivery.pending().contains(destination))
                .map(Delivery::payload).findFirst();
    }

    @Override
    public void delivered(UUID eventId, Destination destination) {
        Delivery delivery = state.outbox().get(eventId);
        if (delivery == null || !delivery.pending().contains(destination)) {
            return;
        }
        EnumSet<Destination> pending = EnumSet.copyOf(delivery.pending());
        pending.remove(destination);
        LinkedHashMap<UUID, Delivery> outbox = new LinkedHashMap<>(state.outbox());
        if (pending.isEmpty()) {
            outbox.remove(eventId);
        } else {
            outbox.put(eventId, new Delivery(delivery.payload(), Set.copyOf(pending)));
        }
        state = new State(state.entries(), state.results(), Collections.unmodifiableMap(outbox));
    }

    @Override
    public boolean hasPendingTransfer(String bindingText) {
        return state.outbox().values().stream()
                .anyMatch(delivery -> delivery.payload().sourceId() != null
                        && delivery.payload().bindingText().equals(bindingText));
    }
}
