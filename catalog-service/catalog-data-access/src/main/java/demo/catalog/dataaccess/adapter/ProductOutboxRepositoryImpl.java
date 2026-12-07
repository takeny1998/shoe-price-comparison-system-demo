package demo.catalog.dataaccess.adapter;

import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction.State;
import demo.catalog.dataaccess.mapper.ProductOutboxDataAccessMapper;
import demo.catalog.dataaccess.mapper.ProductOutboxDataAccessMapper.Snapshot;
import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxRepositoryImpl implements ProductOutboxRepository {
    private final CatalogMemoryTransaction transaction;
    private final ProductOutboxDataAccessMapper mapper = new ProductOutboxDataAccessMapper();

    @Override
    public void saveInterpretation(final ProductOutboxMessage request) {
        synchronized (transaction) {
            final MemoryOutbox<Snapshot> pending = transaction.state().pending().copy();
            pending.save(request.messageId(), mapper.toSnapshot(request));
            transaction.updateState(new State(transaction.state().entries(), transaction.state().references(), pending));
        }
    }

    @Override
    public List<ProductOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pending().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(type))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateInterpretationStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            final MemoryOutbox<Snapshot> pending = transaction.state().pending().copy();
            pending.updateStatus(messageId, status);
            transaction.updateState(new State(transaction.state().entries(), transaction.state().references(), pending));
        }
    }
}
