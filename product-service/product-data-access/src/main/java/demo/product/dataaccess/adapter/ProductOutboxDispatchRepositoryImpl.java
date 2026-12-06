package demo.product.dataaccess.adapter;

import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxDispatchRepositoryImpl implements ProductOutboxDispatchRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public List<Transmission> pending() {
        synchronized (transaction) {
            return List.copyOf(transaction.state.pending().values());
        }
    }

    @Override
    public void markPublished(final UUID messageId) {
        synchronized (transaction) {
            transaction.state.pending().remove(messageId);
        }
    }
}
