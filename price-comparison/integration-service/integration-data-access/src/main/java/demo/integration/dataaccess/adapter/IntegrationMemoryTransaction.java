package demo.integration.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.dataaccess.entity.IntegrationContributionOutboxEntity;
import demo.integration.dataaccess.entity.IntegrationEntity;
import demo.integration.dataaccess.entity.ObservationOutboxEntity;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class IntegrationMemoryTransaction extends MemoryTransaction<IntegrationMemoryTransaction.State> {
    public IntegrationMemoryTransaction() {
        super(new State(), State::copy);
    }

    State state() {
        return currentState();
    }

    State writableState() {
        return currentWritableState();
    }

    record State(Map<IntegrationId, IntegrationEntity> integrations, Map<UUID, IntegrationId> flowIds,
                 MemoryOutbox<IntegrationContributionOutboxEntity> contributions,
                 MemoryOutbox<ObservationOutboxEntity> observations) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(integrations), new HashMap<>(flowIds), contributions.copy(), observations.copy());
        }
    }
}
