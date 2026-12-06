package demo.product.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxDispatchRepositoryImpl implements ProductOutboxDispatchRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public List<Transmission<?>> findByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state.pending().findByStatus(status);
        }
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state.pending().updateStatus(messageId, status);
        }
    }
}
