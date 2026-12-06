package demo.catalog.dataaccess.mapper;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;

public final class CatalogEntryDataAccessMapper {
    public CatalogEntry toDomain(final CatalogEntrySnapshot snapshot) {
        return new CatalogEntry(snapshot.id(), snapshot.bindings().stream()
                .map(binding -> new CatalogBinding(binding.id(), binding.text()))
                .toList());
    }

    public CatalogEntrySnapshot toSnapshot(final CatalogEntry entry) {
        return new CatalogEntrySnapshot(entry.id(), entry.bindings().stream()
                .map(binding -> new CatalogBindingSnapshot(binding.id(), binding.text()))
                .toList());
    }
}
