package demo.product.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import demo.product.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.product.dataaccess.mapper.MemberOutboxDataAccessMapper;
import demo.product.application.ports.output.transaction.ProductTransaction;
import demo.product.dataaccess.mapper.IntegrationApprovalDataAccessMapper.IntegrationApprovalSnapshot;
import demo.product.dataaccess.mapper.ObservationDataAccessMapper.ObservationSnapshot;
import demo.product.dataaccess.mapper.ProductDataAccessMapper.ProductSnapshot;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class ProductMemoryTransaction extends MemoryTransaction<ProductMemoryTransaction.State>
        implements ProductTransaction {
    public ProductMemoryTransaction() {
        super(new State(), State::copy);
    }

    @Override
    public <T> T execute(final Supplier<T> operation) {
        return executeTransaction(operation);
    }

    State state() {
        return currentState();
    }

    record ApprovalKey(UUID sagaId, boolean cancellation) {}

    record State(Map<ProductId, ProductSnapshot> products, Map<ObservationId, ObservationSnapshot> observations,
                         Map<IntegrationId, IntegrationApprovalSnapshot> approvals, MemoryOutbox<IntegrationOutboxDataAccessMapper.Snapshot> integrationPending,
                         MemoryOutbox<MemberOutboxDataAccessMapper.Snapshot> memberPending,
                         Map<ApprovalKey, IntegrationOutboxDataAccessMapper.Snapshot> approvalResponses,
                         Map<UUID, MemberOutboxDataAccessMapper.Snapshot> profitResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new MemoryOutbox<>(), new HashMap<>(), new HashMap<>());
        }

        private State copy() {
            return new State(new HashMap<>(products), new HashMap<>(observations), new HashMap<>(approvals),
                    integrationPending.copy(), memberPending.copy(), new HashMap<>(approvalResponses), new HashMap<>(profitResponses));
        }
    }
}
