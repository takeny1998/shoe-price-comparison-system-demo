package demo.collection.dataaccess.adapter;

import demo.collection.dataaccess.entity.CollectionEntity;
import demo.collection.dataaccess.entity.ProductEntity;
import demo.collection.dataaccess.entity.ReplacementApprovalEntity;
import demo.collection.dataaccess.entity.ReplacementOutboxEntity;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CollectionMemoryTransaction extends MemoryTransaction<CollectionMemoryTransaction.State> {
    public CollectionMemoryTransaction() {
        super(new State(), State::copy);
    }

    State state() {
        return currentState();
    }

    State writableState() {
        return currentWritableState();
    }

    record ApprovalKey(UUID sagaId, boolean cancellation) {}

    record State(Map<ProductId, ProductEntity> products, Map<CollectionId, CollectionEntity> collections,
                 Map<ReplacementId, ReplacementApprovalEntity> approvals, MemoryOutbox<ReplacementOutboxEntity> replacementPending,
                 Map<ApprovalKey, ReplacementOutboxEntity> approvalResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new HashMap<>());
        }

        private State copy() {
            return new State(new HashMap<>(products), new HashMap<>(collections), new HashMap<>(approvals),
                    replacementPending.copy(), new HashMap<>(approvalResponses));
        }
    }
}
