package demo.integration.dataaccess;

import demo.common.domain.IntegrationId;
import demo.integration.application.ports.output.IntegrationCreationOutbox;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ApprovalSaga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ContributionSaga;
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
    private volatile State state = new State(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Map.of());

    @Override
    public Optional<Integration> findById(final IntegrationId id) {
        return Optional.ofNullable(state.integrations().get(id)).map(mapper::toDomain);
    }

    @Override
    public Optional<IntegrationId> findByFlowId(final UUID flowId) {
        return Optional.ofNullable(state.flowIds().get(flowId));
    }

    @Override
    public Optional<ContributionSaga> findContributionSaga(final UUID sagaId) {
        return Optional.ofNullable(state.contributions().get(sagaId));
    }

    @Override
    public Optional<ApprovalSaga> findApprovalSaga(final UUID sagaId) {
        return Optional.ofNullable(state.approvals().get(sagaId));
    }

    @Override
    public synchronized void commit(final Integration integration, final Optional<ContributionSaga> contribution,
                                    final Optional<ApprovalSaga> approval, final List<Transmission> messages) {
        save(integration, contribution, approval, messages, Optional.empty());
    }

    @Override
    public synchronized void commitCreation(final Integration integration, final ContributionSaga saga,
                                            final Transmission contribution, final CreationResponse response) {
        save(integration, Optional.of(saga), Optional.empty(), List.of(contribution), Optional.of(response));
    }

    private void save(final Integration integration, final Optional<ContributionSaga> contribution,
                      final Optional<ApprovalSaga> approval, final List<Transmission> messages,
                      final Optional<CreationResponse> creationResponse) {
        final HashMap<IntegrationId,IntegrationSnapshot> integrations = new HashMap<>(state.integrations());
        final HashMap<UUID,IntegrationId> flowIds = new HashMap<>(state.flowIds());
        final Map<UUID, ContributionSaga> contributions = new HashMap<>(state.contributions());
        final Map<UUID, ApprovalSaga> approvals = new HashMap<>(state.approvals());
        final LinkedHashMap<UUID,Transmission> outbox = new LinkedHashMap<>(state.outbox());
        integrations.put(integration.id(), mapper.toSnapshot(integration));
        contribution.ifPresent(saga -> contributions.put(saga.sagaId(), saga));
        approval.ifPresent(saga -> approvals.put(saga.sagaId(), saga));
        for (final Transmission message : messages) {
            outbox.putIfAbsent(message.messageId(), message);
        }
        final Map<UUID, CreationResponse> responses = new HashMap<>(state.responses());
        final Map<UUID, CreationResponse> pendingResponses = new LinkedHashMap<>(state.pendingResponses());
        creationResponse.ifPresent(response -> {
            flowIds.put(response.flowId(), integration.id());
            responses.put(response.flowId(), response);
            pendingResponses.put(response.messageId(), response);
        });
        state = new State(Map.copyOf(integrations), Map.copyOf(flowIds), Map.copyOf(contributions), Map.copyOf(approvals),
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
        state = new State(state.integrations(), state.flowIds(), state.contributions(), state.approvals(),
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
        state = new State(state.integrations(), state.flowIds(), state.contributions(), state.approvals(), state.outbox(),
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
        state = new State(state.integrations(), state.flowIds(), state.contributions(), state.approvals(), state.outbox(),
                state.responses(), Collections.unmodifiableMap(pending));
    }

    private record State(Map<IntegrationId, IntegrationSnapshot> integrations, Map<UUID, IntegrationId> flowIds,
                         Map<UUID, ContributionSaga> contributions, Map<UUID, ApprovalSaga> approvals,
                         Map<UUID, Transmission> outbox,
                         Map<UUID, CreationResponse> responses, Map<UUID, CreationResponse> pendingResponses) {}
}
