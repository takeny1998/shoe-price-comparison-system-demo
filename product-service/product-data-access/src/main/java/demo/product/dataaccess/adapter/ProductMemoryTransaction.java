package demo.product.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.outbox.memory.MemoryOutbox;
import demo.product.dataaccess.entity.IntegrationApprovalEntity;
import demo.product.dataaccess.entity.IntegrationOutboxEntity;
import demo.product.dataaccess.entity.MemberOutboxEntity;
import demo.product.dataaccess.entity.ObservationEntity;
import demo.product.dataaccess.entity.ProductEntity;
import demo.transaction.memory.MemoryTransaction;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ProductMemoryTransaction extends MemoryTransaction<ProductMemoryTransaction.State> {
    public ProductMemoryTransaction() {
        super(new State(), State::copy);
    }

    State state() {
        return currentState();
    }

    State writableState() {
        return currentWritableState();
    }

    record ApprovalKey(UUID sagaId, boolean cancellation) {}

    record State(Map<ProductId, ProductEntity> products, Map<ObservationId, ObservationEntity> observations,
                         Map<IntegrationId, IntegrationApprovalEntity> approvals, MemoryOutbox<IntegrationOutboxEntity> integrationPending,
                         MemoryOutbox<MemberOutboxEntity> memberPending,
                         Map<ApprovalKey, IntegrationOutboxEntity> approvalResponses,
                         Map<UUID, MemberOutboxEntity> profitResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new MemoryOutbox<>(), new HashMap<>(), new HashMap<>());
        }

        private State copy() {
            return new State(new HashMap<>(products), new HashMap<>(observations), new HashMap<>(approvals),
                    integrationPending.copy(), memberPending.copy(), new HashMap<>(approvalResponses), new HashMap<>(profitResponses));
        }
    }
}
