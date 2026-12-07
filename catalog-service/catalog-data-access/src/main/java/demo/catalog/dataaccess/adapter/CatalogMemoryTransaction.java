package demo.catalog.dataaccess.adapter;

import demo.catalog.dataaccess.mapper.ProductOutboxDataAccessMapper.Snapshot;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository.BindingReference;
import demo.catalog.dataaccess.mapper.CatalogEntrySnapshot;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import demo.outbox.memory.MemoryOutbox;
import demo.transaction.memory.MemoryTransaction;
import java.util.Map;
import java.util.function.UnaryOperator;

public final class CatalogMemoryTransaction extends MemoryTransaction<CatalogMemoryTransaction.State> {
    public CatalogMemoryTransaction() {
        super(new State(Map.of(), Map.of(), new MemoryOutbox<>()), UnaryOperator.identity());
    }

    State state() {
        return currentState();
    }


    void updateState(final State nextState) {
        replaceState(nextState);
    }

    record State(Map<CatalogEntryId, CatalogEntrySnapshot> entries,
                         Map<ObservationId, BindingReference> references,
                         MemoryOutbox<Snapshot> pending) {}
}
