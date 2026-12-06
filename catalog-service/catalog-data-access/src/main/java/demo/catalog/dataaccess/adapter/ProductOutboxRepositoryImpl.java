package demo.catalog.dataaccess.adapter;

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
            final Map<UUID, InterpretationRequest> pending = new LinkedHashMap<>(transaction.state.pending());
            pending.put(request.messageId(), request);
            transaction.state = new State(transaction.state.entries(), transaction.state.references(), Collections.unmodifiableMap(pending));
        }
    }

    @Override
    public List<InterpretationRequest> pendingInterpretations() {
        synchronized (transaction) {
            return List.copyOf(transaction.state.pending().values());
        }
    }

    @Override
    public void markInterpretationPublished(final UUID messageId) {
        synchronized (transaction) {
            final Map<UUID, InterpretationRequest> pending = new LinkedHashMap<>(transaction.state.pending());
            pending.remove(messageId);
            transaction.state = new State(transaction.state.entries(), transaction.state.references(), Collections.unmodifiableMap(pending));
        }
    }
}
