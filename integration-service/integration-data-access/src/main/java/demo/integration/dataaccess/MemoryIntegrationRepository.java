package demo.integration.dataaccess;

import demo.common.domain.IntegrationId;
import demo.integration.application.ports.output.IntegrationCreationOutbox;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Transmission;
import demo.integration.domain.entity.Integration;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MemoryIntegrationRepository implements IntegrationRepository, IntegrationWorkflowStore, IntegrationCreationOutbox {
    private final IntegrationDataAccessMapper mapper = new IntegrationDataAccessMapper();
    private volatile State state = new State(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of());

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
    public synchronized void commit(final Integration integration, final Saga saga, final List<Transmission> messages) {
        save(integration, saga, messages, Optional.empty());
    }

    @Override
    public synchronized void commitCreation(final Integration integration, final Saga saga,
                                            final Transmission contribution, final CreationResponse response) {
        save(integration, saga, List.of(contribution), Optional.of(response));
    }

    private void save(final Integration integration, final Saga saga, final List<Transmission> messages,
                      final Optional<CreationResponse> creationResponse) {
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
        final Map<UUID, CreationResponse> responses = new HashMap<>(state.responses());
        final Map<UUID, CreationResponse> pendingResponses = new LinkedHashMap<>(state.pendingResponses());
        creationResponse.ifPresent(response -> {
            responses.put(response.flowId(), response);
            pendingResponses.put(response.messageId(), response);
        });
        state = new State(Map.copyOf(integrations), Map.copyOf(flowIds), Map.copyOf(sagas),
                Collections.unmodifiableMap(outbox), Map.copyOf(responses), Collections.unmodifiableMap(pendingResponses));
    }

    @Override
    public List<Transmission> pending() {
        return List.copyOf(state.outbox().values());
    }

    @Override
    public synchronized void markPublished(final UUID messageId) {
        final LinkedHashMap<UUID,Transmission> outbox = new LinkedHashMap<>(state.outbox());
        outbox.remove(messageId);
        state = new State(state.integrations(), state.flowIds(), state.sagas(),
                Collections.unmodifiableMap(outbox), state.responses(), state.pendingResponses());
    }

    @Override
    public Optional<CreationResponse> findCreationResponse(final UUID flowId) {
        return Optional.ofNullable(state.responses().get(flowId));
    }

    @Override
    public synchronized void queueCreationResponse(final CreationResponse response) {
        final Map<UUID, CreationResponse> pending = new LinkedHashMap<>(state.pendingResponses());
        pending.putIfAbsent(response.messageId(), response);
        state = new State(state.integrations(), state.flowIds(), state.sagas(), state.outbox(),
                state.responses(), Collections.unmodifiableMap(pending));
    }

    @Override
    public List<CreationResponse> pendingCreationResponses() {
        return List.copyOf(state.pendingResponses().values());
    }

    @Override
    public synchronized void markCreationResponsePublished(final UUID messageId) {
        final Map<UUID, CreationResponse> pending = new LinkedHashMap<>(state.pendingResponses());
        pending.remove(messageId);
        state = new State(state.integrations(), state.flowIds(), state.sagas(), state.outbox(),
                state.responses(), Collections.unmodifiableMap(pending));
    }

    private record State(Map<IntegrationId, IntegrationSnapshot> integrations, Map<UUID, IntegrationId> flowIds,
                         Map<UUID, Saga> sagas, Map<UUID, Transmission> outbox,
                         Map<UUID, CreationResponse> responses, Map<UUID, CreationResponse> pendingResponses) {}
}
