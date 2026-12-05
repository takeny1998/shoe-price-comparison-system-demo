package demo.catalog.dataaccess;

import demo.catalog.application.ports.output.CatalogEntryRepository;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.BindingText;
import demo.common.domain.CatalogEntryId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class MemoryCatalogEntryRepository implements CatalogEntryRepository {
    private final CatalogEntryDataAccessMapper mapper = new CatalogEntryDataAccessMapper();
    private Map<CatalogEntryId, CatalogEntrySnapshot> entries = Map.of();

    @Override
    public Optional<CatalogEntry> findById(final CatalogEntryId id) {
        return Optional.ofNullable(entries.get(id)).map(mapper::toDomain);
    }

    @Override
    public List<CatalogEntry> findByBindings(final List<CatalogBinding> candidates) {
        final Set<BindingText> texts = candidates.stream().map(CatalogBinding::text).collect(Collectors.toSet());
        return entries.values().stream()
                .filter(entry -> entry.bindings().stream().anyMatch(binding -> texts.contains(binding.text())))
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void save(final CatalogEntry entry) {
        saveAll(List.of(entry));
    }

    @Override
    public void saveAll(final List<CatalogEntry> changed) {
        final Map<CatalogEntryId, CatalogEntrySnapshot> next = new HashMap<>(entries);
        for (final CatalogEntry entry : changed) {
            next.put(entry.id(), mapper.toSnapshot(entry));
        }
        entries = Map.copyOf(next);
    }
}
