package demo.catalog.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction.State;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxRepositoryImpl implements ProductOutboxRepository {
    private final CatalogMemoryTransaction transaction;

    @Override
    public void saveInterpretation(final InterpretationRequest request) {
        synchronized (transaction) {
            final MemoryOutbox<InterpretationRequest> pending = transaction.state.pending().copy();
            pending.save(request.messageId(), request);
            transaction.state = new State(transaction.state.entries(), transaction.state.references(), pending);
        }
    }

    @Override
    public List<InterpretationRequest> findInterpretationsByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state.pending().findByStatus(status);
        }
    }

    @Override
    public void updateInterpretationStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            final MemoryOutbox<InterpretationRequest> pending = transaction.state.pending().copy();
            pending.updateStatus(messageId, status);
            transaction.state = new State(transaction.state.entries(), transaction.state.references(), pending);
        }
    }
}
