package demo.integration.dataaccess.adapter;

import demo.outbox.memory.MemoryOutbox;
import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository.ContributionSaga;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.ApprovalSaga;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;
import demo.integration.application.ports.output.transaction.IntegrationTransaction;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper.IntegrationSnapshot;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class IntegrationMemoryTransaction implements IntegrationTransaction {
    State state = new State();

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

    record State(Map<IntegrationId, IntegrationSnapshot> integrations, Map<UUID, IntegrationId> flowIds,
                         Map<UUID, ContributionSaga> contributions, Map<UUID, ApprovalSaga> approvals,
                         MemoryOutbox<Transmission<?>> requests, Map<UUID, CreationResponse> responses,
                         MemoryOutbox<CreationResponse> pendingResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(),
                    new HashMap<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(integrations), new HashMap<>(flowIds), new HashMap<>(contributions),
                    new HashMap<>(approvals), requests.copy(), new HashMap<>(responses),
                    pendingResponses.copy());
        }
    }
}
