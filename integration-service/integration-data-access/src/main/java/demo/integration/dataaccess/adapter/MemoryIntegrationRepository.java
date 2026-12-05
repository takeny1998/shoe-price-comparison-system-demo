package demo.integration.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.message.IntegrationOutbox;
import demo.integration.application.ports.output.message.IntegrationOutbox.Payload;
import demo.integration.application.ports.output.repository.IntegrationCommitPort;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.saga.SagaStatus;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper.Snapshot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MemoryIntegrationRepository implements IntegrationRepository, IntegrationCommitPort, IntegrationOutbox {
    private record Saved(Snapshot integration, UUID eventId, UUID sagaId, SagaStatus status) {}
    private record State(Map<IntegrationId, Saved> rounds, Map<UUID, IntegrationId> events, List<Payload> outbox) {}

    private final IntegrationDataAccessMapper mapper;
    private State state = new State(Map.of(), Map.of(), List.of());

    public MemoryIntegrationRepository(IntegrationDataAccessMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public Optional<SagaRow> byEvent(UUID eventId) {
        return Optional.ofNullable(state.events().get(eventId)).flatMap(this::byIntegration);
    }

    @Override
    public Optional<SagaRow> byIntegration(IntegrationId id) {
        return Optional.ofNullable(state.rounds().get(id)).map(row ->
                new SagaRow(mapper.toDomain(row.integration()), row.eventId(), row.sagaId(), row.status()));
    }

    @Override
    public void commit(SagaRow saga, Optional<Payload> newObligation) {
        LinkedHashMap<IntegrationId, Saved> rounds = new LinkedHashMap<>(state.rounds());
        LinkedHashMap<UUID, IntegrationId> events = new LinkedHashMap<>(state.events());
        ArrayList<Payload> outbox = new ArrayList<>(state.outbox());
        IntegrationId id = saga.integration().id();
        rounds.put(id, new Saved(mapper.toSnapshot(saga.integration()), saga.eventId(), saga.sagaId(), saga.status()));
        events.put(saga.eventId(), id);
        newObligation.ifPresent(outbox::add);
        state = new State(Map.copyOf(rounds), Map.copyOf(events), List.copyOf(outbox));
    }

    @Override
    public Optional<Payload> next() {
        return state.outbox().stream().findFirst();
    }

    @Override
    public void delivered(Payload payload) {
        ArrayList<Payload> outbox = new ArrayList<>(state.outbox());
        outbox.remove(payload);
        state = new State(state.rounds(), state.events(), List.copyOf(outbox));
    }
}
