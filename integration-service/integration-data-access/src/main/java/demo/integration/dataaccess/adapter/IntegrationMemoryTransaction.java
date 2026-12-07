package demo.integration.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.transaction.IntegrationTransaction;
import demo.integration.dataaccess.mapper.IntegrationDataAccessMapper.IntegrationSnapshot;
import demo.outbox.memory.MemoryOutbox;
import demo.integration.dataaccess.mapper.IntegrationContributionOutboxDataAccessMapper;
import demo.integration.dataaccess.mapper.ObservationOutboxDataAccessMapper;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class IntegrationMemoryTransaction extends MemoryTransaction<IntegrationMemoryTransaction.State>
        implements IntegrationTransaction {
    public IntegrationMemoryTransaction() {
        super(new State(), State::copy);
    }

    @Override
    public void execute(final Runnable operation) {
        executeTransaction(operation);
    }

    State state() {
        return currentState();
    }

    record State(Map<IntegrationId, IntegrationSnapshot> integrations, Map<UUID, IntegrationId> flowIds,
                 MemoryOutbox<IntegrationContributionOutboxDataAccessMapper.Snapshot> contributions,
                 MemoryOutbox<ObservationOutboxDataAccessMapper.Snapshot> observations) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(integrations), new HashMap<>(flowIds), contributions.copy(), observations.copy());
        }
    }
}
