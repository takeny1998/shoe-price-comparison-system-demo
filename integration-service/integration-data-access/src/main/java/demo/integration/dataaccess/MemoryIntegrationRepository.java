package demo.integration.dataaccess;

import demo.common.domain.IntegrationId;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Transmission;
import demo.integration.domain.entity.Integration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MemoryIntegrationRepository implements IntegrationRepository, IntegrationWorkflowStore {
    private final IntegrationDataAccessMapper mapper = new IntegrationDataAccessMapper();
    private State state = new State(Map.of(), Map.of(), Map.of(), Map.of());

    @Override
    public Optional<Integration> findById(final IntegrationId id) {
        return Optional.ofNullable(state.integrations().get(id)).map(mapper::toDomain);
    }

    @Override
    public Optional<IntegrationId> findByFlowId(final UUID flowId) {
        return Optional.ofNullable(state.flowIds().get(flowId));
    }

    @Override
    public Optional<Saga> findSaga(final UUID sagaId) {
        return Optional.ofNullable(state.sagas().get(sagaId));
    }

    @Override
    public void commit(final Integration integration, final Saga saga, final List<Transmission> messages) {
        final HashMap<IntegrationId,IntegrationSnapshot> integrations = new HashMap<>(state.integrations());
        final HashMap<UUID,IntegrationId> flowIds = new HashMap<>(state.flowIds());
        final HashMap<UUID,Saga> sagas = new HashMap<>(state.sagas());
        final LinkedHashMap<UUID,Transmission> outbox = new LinkedHashMap<>(state.outbox());
        integrations.put(integration.id(), mapper.toSnapshot(integration));
        flowIds.putIfAbsent(saga.flowId(), integration.id());
        sagas.put(saga.sagaId(), saga);
        for (final Transmission message : messages) {
            outbox.putIfAbsent(message.messageId(), message);
        }
        state = new State(Map.copyOf(integrations), Map.copyOf(flowIds), Map.copyOf(sagas),
                java.util.Collections.unmodifiableMap(outbox));
    }

    @Override
    public List<Transmission> pending() {
        return List.copyOf(state.outbox().values());
    }

    @Override
    public void markPublished(final UUID messageId) {
        final LinkedHashMap<UUID,Transmission> outbox = new LinkedHashMap<>(state.outbox());
        outbox.remove(messageId);
        state = new State(state.integrations(), state.flowIds(), state.sagas(),
                java.util.Collections.unmodifiableMap(outbox));
    }

    private record State(Map<IntegrationId, IntegrationSnapshot> integrations, Map<UUID, IntegrationId> flowIds,
                         Map<UUID, Saga> sagas, Map<UUID, Transmission> outbox) {}
}
