package demo.member.dataaccess.adapter;

import demo.common.domain.valueobject.MemberId;
import demo.member.dataaccess.entity.DeliveryOutboxEntity;
import demo.member.dataaccess.entity.MemberEntity;
import demo.member.dataaccess.entity.NotificationEntity;
import demo.member.dataaccess.entity.OpportunityOutboxEntity;
import demo.member.dataaccess.entity.ProductOutboxEntity;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MemberMemoryTransaction extends MemoryTransaction<MemberMemoryTransaction.State> {
    public MemberMemoryTransaction() {
        super(new State(), State::copy);
    }

    State state() {
        return currentState();
    }

    State writableState() {
        return currentWritableState();
    }

    record State(Map<MemberId, MemberEntity> members, Map<CandidateKey, UUID> candidateSagas,
                         MemoryOutbox<ProductOutboxEntity> pendingCalculations, Map<CandidateKey, OpportunityOutboxEntity> receipts,
                         MemoryOutbox<OpportunityOutboxEntity> pendingReceipts, Map<NotificationKey, NotificationEntity> notifications,
                         MemoryOutbox<DeliveryOutboxEntity> pendingDeliveries) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new HashMap<>(),
                    new MemoryOutbox<>(), new HashMap<>(), new MemoryOutbox<>());
        }

        private State copy() {
            return new State(new HashMap<>(members), new HashMap<>(candidateSagas), pendingCalculations.copy(),
                    new HashMap<>(receipts), pendingReceipts.copy(), new HashMap<>(notifications),
                    pendingDeliveries.copy());
        }
    }

    record CandidateKey(MemberId memberId, UUID profitId, UUID flowId) {}

    record NotificationKey(MemberId memberId, UUID profitId) {}
}
