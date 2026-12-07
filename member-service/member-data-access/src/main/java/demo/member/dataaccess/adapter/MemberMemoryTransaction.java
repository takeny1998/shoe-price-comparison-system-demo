package demo.member.dataaccess.adapter;

import demo.common.domain.valueobject.MemberId;
import demo.member.dataaccess.mapper.DeliveryOutboxDataAccessMapper;
import demo.member.dataaccess.mapper.OpportunityOutboxDataAccessMapper;
import demo.member.dataaccess.mapper.ProductOutboxDataAccessMapper;
import demo.member.application.ports.output.transaction.MemberNotificationTransaction;
import demo.member.dataaccess.mapper.NotificationDataAccessMapper.NotificationSnapshot;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MemberMemoryTransaction extends MemoryTransaction<MemberMemoryTransaction.State>
        implements MemberNotificationTransaction {
    public MemberMemoryTransaction() {
        super(new State(), State::copy);
    }

    @Override
    public void execute(final Runnable operation) {
        executeTransaction(operation);
    }

    State state() {
        return currentState();
    }

    record State(Map<CandidateKey, UUID> candidateSagas,
                         MemoryOutbox<ProductOutboxDataAccessMapper.Snapshot> pendingCalculations, Map<CandidateKey, OpportunityOutboxDataAccessMapper.Snapshot> receipts,
                         MemoryOutbox<OpportunityOutboxDataAccessMapper.Snapshot> pendingReceipts, Map<NotificationKey, NotificationSnapshot> notifications,
                         MemoryOutbox<DeliveryOutboxDataAccessMapper.Snapshot> pendingDeliveries) {
        private State() {
            this(new HashMap<>(), new MemoryOutbox<>(), new HashMap<>(),
                    new MemoryOutbox<>(), new HashMap<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(candidateSagas), pendingCalculations.copy(),
                    new HashMap<>(receipts), pendingReceipts.copy(), new HashMap<>(notifications),
                    pendingDeliveries.copy());
        }
    }

    record CandidateKey(MemberId memberId, UUID profitId, UUID flowId) {}

    record NotificationKey(MemberId memberId, UUID profitId) {}
}
