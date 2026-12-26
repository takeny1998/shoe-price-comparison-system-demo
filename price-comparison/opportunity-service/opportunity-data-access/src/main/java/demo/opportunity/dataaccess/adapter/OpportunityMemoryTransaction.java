package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.opportunity.dataaccess.entity.ContributionEntity;
import demo.opportunity.dataaccess.entity.IntegrationOutboxEntity;
import demo.opportunity.dataaccess.entity.OpportunityEntity;
import demo.opportunity.dataaccess.entity.ProfitEntity;
import demo.opportunity.domain.valueobject.OpportunityId;
import demo.opportunity.domain.valueobject.ProfitId;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class OpportunityMemoryTransaction extends MemoryTransaction<OpportunityMemoryTransaction.State> {
    public OpportunityMemoryTransaction() {
        super(new State(), State::copy);
    }

    State state() {
        return currentState();
    }

    State writableState() {
        return currentWritableState();
    }

    record ResponseKey(UUID sagaId, boolean cancellation) {}

    record State(Map<ReplacementId, ContributionEntity> contributions,
                         Map<OpportunityId, OpportunityEntity> opportunities, Map<ProfitId, ProfitEntity> profits,
                         Map<ResponseKey, IntegrationOutboxEntity> responses, MemoryOutbox<IntegrationOutboxEntity> pendingResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(contributions), new HashMap<>(opportunities), new HashMap<>(profits),
                    new HashMap<>(responses), pendingResponses.copy());
        }
    }
}
