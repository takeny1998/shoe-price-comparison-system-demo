package demo.product.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxDispatchRepositoryImpl implements ProductOutboxDispatchRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public List<ProductOutboxMessage<?>> findByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pending().findByStatus(status);
        }
    }

}
