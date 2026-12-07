package demo.catalog.dataaccess.adapter;

import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository.BindingReference;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction.State;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.ObservationId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CatalogBindingReferenceRepositoryImpl implements CatalogBindingReferenceRepository {
    private final CatalogMemoryTransaction transaction;

    @Override
    public List<BindingReference> findByBindingIds(final List<CatalogBindingId> bindingIds) {
        synchronized (transaction) {
            final Set<CatalogBindingId> moved = Set.copyOf(bindingIds);
            return transaction.state().references().values().stream().filter(reference -> moved.contains(reference.bindingId())).toList();
        }
    }

    @Override
    public void saveReference(final BindingReference reference) {
        synchronized (transaction) {
            final Map<ObservationId, BindingReference> references = new HashMap<>(transaction.state().references());
            references.put(reference.observationId(), reference);
            transaction.updateState(new State(transaction.state().entries(), Map.copyOf(references), transaction.state().pending()));
        }
    }
}
