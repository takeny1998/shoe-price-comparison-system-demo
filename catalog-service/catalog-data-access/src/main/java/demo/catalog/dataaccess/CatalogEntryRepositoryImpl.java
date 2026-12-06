package demo.catalog.dataaccess;

import demo.catalog.application.ports.output.repository.CatalogEntryRepository;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import demo.catalog.dataaccess.CatalogMemoryTransaction.State;

@RequiredArgsConstructor
public final class CatalogEntryRepositoryImpl implements CatalogEntryRepository {
    private final CatalogMemoryTransaction transaction;
    private final CatalogEntryDataAccessMapper mapper = new CatalogEntryDataAccessMapper();

    @Override
    public Optional<CatalogEntry> findById(final CatalogEntryId id) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state.entries().get(id)).map(mapper::toDomain);
        }
    }

    @Override
    public List<CatalogEntry> findByBindings(final List<BindingText> candidates) {
        synchronized (transaction) {
            final Set<BindingText> texts = Set.copyOf(candidates);
            return transaction.state.entries().values().stream()
                    .filter(entry -> entry.bindings().stream().anyMatch(binding -> texts.contains(binding.text())))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void save(final CatalogEntry entry) {
        saveAll(List.of(entry));
    }

    @Override
    public void saveAll(final List<CatalogEntry> changed) {
        synchronized (transaction) {
            final Map<CatalogEntryId, CatalogEntrySnapshot> entries = new HashMap<>(transaction.state.entries());
            for (final CatalogEntry entry : changed) {
                entries.put(entry.id(), mapper.toSnapshot(entry));
            }
            transaction.state = new State(Map.copyOf(entries), transaction.state.references(), transaction.state.pending());
        }
    }
}
