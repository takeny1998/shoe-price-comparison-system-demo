package demo.integration.dataaccess;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.integration.application.ports.output.repository.IntegrationCreationOutboxRepository;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.transaction.IntegrationTransaction;
import demo.integration.domain.entity.Integration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class MemoryIntegrationRepository implements IntegrationRepository, IntegrationContributionOutboxRepository,
        ObservationOutboxRepository, IntegrationCreationOutboxRepository, IntegrationOutboxDispatchRepository, IntegrationTransaction {
    private final IntegrationDataAccessMapper mapper = new IntegrationDataAccessMapper();
    private State state = new State();

    @Override
    public synchronized void execute(final Runnable operation) {
        final State previous = state;
        state = previous.copy();
        boolean committed = false;
        try {
            operation.run();
            committed = true;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    @Override
    public synchronized void saveCreated(final Integration integration, final UUID flowId) {
        save(integration);
        state.flowIds().put(flowId, integration.id());
    }

    @Override
    public synchronized void save(final Integration integration) {
        state.integrations().put(integration.id(), mapper.toSnapshot(integration));
    }

    @Override
    public synchronized Optional<Integration> findById(final IntegrationId id) {
        return Optional.ofNullable(state.integrations().get(id)).map(mapper::toDomain);
    }

    @Override
    public synchronized Optional<IntegrationId> findByFlowId(final UUID flowId) {
        return Optional.ofNullable(state.flowIds().get(flowId));
    }

    @Override
    public synchronized Optional<ContributionSaga> findContributionSaga(final UUID sagaId) {
        return Optional.ofNullable(state.contributions().get(sagaId));
    }

    @Override
    public synchronized Optional<ApprovalSaga> findApprovalSaga(final UUID sagaId) {
        return Optional.ofNullable(state.approvals().get(sagaId));
    }

    @Override
    public synchronized void saveContributionSaga(final ContributionSaga saga) {
        state.contributions().put(saga.sagaId(), saga);
    }

    @Override
    public synchronized void saveApprovalSaga(final ApprovalSaga saga) {
        state.approvals().put(saga.sagaId(), saga);
    }

    @Override
    public synchronized void saveContributionRequest(final Transmission message) {
        state.requests().putIfAbsent(message.messageId(), message);
    }

    @Override
    public synchronized void saveObservationRequest(final Transmission message) {
        state.requests().putIfAbsent(message.messageId(), message);
    }

    @Override
    public synchronized List<Transmission> pending() {
        return List.copyOf(state.requests().values());
    }

    @Override
    public synchronized void markPublished(final UUID messageId) {
        state.requests().remove(messageId);
    }

    @Override
    public synchronized Optional<CreationResponse> findCreationResponse(final UUID flowId) {
        return Optional.ofNullable(state.responses().get(flowId));
    }

    @Override
    public synchronized void saveCreationResponse(final CreationResponse response) {
        state.responses().put(response.flowId(), response);
        queueCreationResponse(response);
    }

    @Override
    public synchronized void queueCreationResponse(final CreationResponse response) {
        state.pendingResponses().putIfAbsent(response.messageId(), response);
    }

    @Override
    public synchronized List<CreationResponse> pendingCreationResponses() {
        return List.copyOf(state.pendingResponses().values());
    }

    @Override
    public synchronized void markCreationResponsePublished(final UUID messageId) {
        state.pendingResponses().remove(messageId);
    }

    private record State(Map<IntegrationId, IntegrationSnapshot> integrations, Map<UUID, IntegrationId> flowIds,
                         Map<UUID, ContributionSaga> contributions, Map<UUID, ApprovalSaga> approvals,
                         Map<UUID, Transmission> requests, Map<UUID, CreationResponse> responses,
                         Map<UUID, CreationResponse> pendingResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new LinkedHashMap<>(),
                    new HashMap<>(), new LinkedHashMap<>());
        }

        private State copy() {
            return new State(new HashMap<>(integrations), new HashMap<>(flowIds), new HashMap<>(contributions),
                    new HashMap<>(approvals), new LinkedHashMap<>(requests), new HashMap<>(responses),
                    new LinkedHashMap<>(pendingResponses));
        }
    }
}
