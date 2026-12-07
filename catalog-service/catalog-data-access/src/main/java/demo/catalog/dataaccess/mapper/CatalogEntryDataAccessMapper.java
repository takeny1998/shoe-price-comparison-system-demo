package demo.catalog.dataaccess.mapper;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;

public final class CatalogEntryDataAccessMapper {
    public CatalogEntry toDomain(final CatalogEntrySnapshot snapshot) {
        return CatalogEntry.builder()
                .id(snapshot.id())
                .bindings(snapshot.bindings().stream()
                        .map(binding -> CatalogBinding.builder()
                                .id(binding.id())
                                .text(binding.text())
                                .build())
                        .toList())
                .build();
    }

    public CatalogEntrySnapshot toSnapshot(final CatalogEntry entry) {
        return CatalogEntrySnapshot.builder()
                .id(entry.registeredId())
                .bindings(entry.bindings().stream()
                        .map(binding -> CatalogBindingSnapshot.builder()
                                .id(binding.bindingId())
                                .text(binding.text())
                                .build())
                        .toList())
                .build();
    }
}
