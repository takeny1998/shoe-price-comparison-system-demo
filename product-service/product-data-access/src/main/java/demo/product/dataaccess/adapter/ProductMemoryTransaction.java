package demo.product.dataaccess.adapter;

import demo.outbox.memory.MemoryOutbox;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.product.application.ports.output.transaction.ProductTransaction;
import demo.product.dataaccess.mapper.IntegrationApprovalDataAccessMapper.IntegrationApprovalSnapshot;
import demo.product.dataaccess.mapper.ObservationDataAccessMapper.ObservationSnapshot;
import demo.product.dataaccess.mapper.ProductDataAccessMapper.ProductSnapshot;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class ProductMemoryTransaction implements ProductTransaction {
    State state = new State();

    @Override
    public synchronized <T> T execute(final Supplier<T> operation) {
        final State previous = state;
        state = previous.copy();
        boolean committed = false;
        try {
            final T result = operation.get();
            committed = true;
            return result;
        } finally {
            if (!committed) {
                state = previous;
            }
        }
    }

    record ApprovalKey(UUID sagaId, boolean cancellation) {}

    record State(Map<ProductId, ProductSnapshot> products, Map<ObservationId, ObservationSnapshot> observations,
                         Map<IntegrationId, IntegrationApprovalSnapshot> approvals, MemoryOutbox<Transmission<?>> pending,
                         Map<ApprovalKey, Transmission<?>> approvalResponses, Map<UUID, Transmission<?>> profitResponses) {
        private State() {
            this(new HashMap<>(), new HashMap<>(), new HashMap<>(), new MemoryOutbox<>(), new HashMap<>(), new HashMap<>());
        }

        private State copy() {
            return new State(new HashMap<>(products), new HashMap<>(observations), new HashMap<>(approvals),
                    pending.copy(), new HashMap<>(approvalResponses), new HashMap<>(profitResponses));
        }
    }
}
