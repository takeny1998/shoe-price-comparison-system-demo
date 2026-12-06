package demo.catalog.dataaccess.adapter;

import demo.outbox.memory.MemoryOutbox;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository.BindingReference;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import demo.catalog.application.ports.output.transaction.CatalogTransaction;
import demo.catalog.dataaccess.mapper.CatalogEntrySnapshot;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public final class CatalogMemoryTransaction implements CatalogTransaction {
    State state = new State(Map.of(), Map.of(), new MemoryOutbox<>());

    @Override
    public synchronized <T> T execute(final Supplier<T> operation) {
        final State previous = state;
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

    record State(Map<CatalogEntryId, CatalogEntrySnapshot> entries,
                         Map<ObservationId, BindingReference> references,
                         MemoryOutbox<InterpretationRequest> pending) {}
}
