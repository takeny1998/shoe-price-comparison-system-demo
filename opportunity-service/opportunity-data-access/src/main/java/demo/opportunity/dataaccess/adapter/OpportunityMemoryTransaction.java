package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.opportunity.dataaccess.mapper.NotificationOutboxDataAccessMapper;
import demo.opportunity.application.ports.output.transaction.OpportunityTransaction;
import demo.opportunity.dataaccess.mapper.ContributionDataAccessMapper.ContributionSnapshot;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper.OpportunitySnapshot;
import demo.opportunity.dataaccess.mapper.ProfitDataAccessMapper.ProfitSnapshot;
import demo.opportunity.domain.valueobject.OpportunityId;
import demo.opportunity.domain.valueobject.ProfitId;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class OpportunityMemoryTransaction extends MemoryTransaction<OpportunityMemoryTransaction.State>
        implements OpportunityTransaction {
    public OpportunityMemoryTransaction() {
        this(() -> {});
    }

    public OpportunityMemoryTransaction(final Runnable beforeCommit) {
        super(new State(), State::copy, beforeCommit);
    }

    @Override
    public void execute(final Runnable operation) {
        executeTransaction(operation);
    }

    State state() {
        return currentState();
    }

    record ResponseKey(UUID sagaId, boolean cancellation) {}

    record State(Map<IntegrationId, ContributionSnapshot> contributions,
                         Map<OpportunityId, OpportunitySnapshot> opportunities, Map<ProfitId, ProfitSnapshot> profits,
                         Map<ResponseKey, IntegrationOutboxDataAccessMapper.Snapshot> responses, MemoryOutbox<IntegrationOutboxDataAccessMapper.Snapshot> pendingResponses,
                         MemoryOutbox<NotificationOutboxDataAccessMapper.Snapshot> notices) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(contributions), new HashMap<>(opportunities), new HashMap<>(profits),
                    new HashMap<>(responses), pendingResponses.copy(), notices.copy());
        }
    }
}
