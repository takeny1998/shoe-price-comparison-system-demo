package demo.catalog.dataaccess.adapter;

import demo.catalog.application.outbox.model.product.InterpretationRequest;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction.State;
import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxRepositoryImpl implements ProductOutboxRepository {
    private final CatalogMemoryTransaction transaction;

    @Override
    public void saveInterpretation(final InterpretationRequest request) {
        synchronized (transaction) {
            final MemoryOutbox<InterpretationRequest> pending = transaction.state().pending().copy();
            pending.save(request.messageId(), request);
            transaction.updateState(new State(transaction.state().entries(), transaction.state().references(), pending));
        }
    }

    @Override
    public List<InterpretationRequest> findInterpretationsByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pending().findByStatus(status);
        }
    }

    @Override
    public void updateInterpretationStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            final MemoryOutbox<InterpretationRequest> pending = transaction.state().pending().copy();
            pending.updateStatus(messageId, status);
            transaction.updateState(new State(transaction.state().entries(), transaction.state().references(), pending));
        }
    }
}
