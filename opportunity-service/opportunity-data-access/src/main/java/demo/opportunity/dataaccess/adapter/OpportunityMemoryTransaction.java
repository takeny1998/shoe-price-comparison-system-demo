package demo.opportunity.dataaccess.adapter;

import demo.outbox.memory.MemoryOutbox;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import demo.opportunity.application.ports.output.transaction.OpportunityTransaction;
import demo.opportunity.dataaccess.mapper.ContributionDataAccessMapper.ContributionSnapshot;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper.OpportunitySnapshot;
import demo.opportunity.dataaccess.mapper.ProfitDataAccessMapper.ProfitSnapshot;
import demo.opportunity.domain.valueobject.OpportunityId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityMemoryTransaction implements OpportunityTransaction {
    State state = new State();
    private final Runnable beforeCommit;

    public OpportunityMemoryTransaction() {
        this(() -> {});
    }

    @Override
    public synchronized void execute(final Runnable operation) {
        final State previous = state;
        state = previous.copy();
        boolean committed = false;
        try {
            operation.run();
            beforeCommit.run();
            committed = true;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    record ResponseKey(UUID sagaId, boolean cancellation) {}

    record State(Map<IntegrationId, ContributionSnapshot> contributions,
                         Map<OpportunityId, OpportunitySnapshot> opportunities, Map<ProfitId, ProfitSnapshot> profits,
                         Map<ResponseKey, ContributionResponse> responses, MemoryOutbox<ContributionResponse> pendingResponses,
                         MemoryOutbox<NotificationOutboxMessage> notices) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(contributions), new HashMap<>(opportunities), new HashMap<>(profits),
                    new HashMap<>(responses), pendingResponses.copy(), notices.copy());
        }
    }
}
