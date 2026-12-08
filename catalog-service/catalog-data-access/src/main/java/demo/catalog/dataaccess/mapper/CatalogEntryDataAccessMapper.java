package demo.catalog.dataaccess.mapper;

import demo.catalog.dataaccess.entity.CatalogBindingEntity;
import demo.catalog.dataaccess.entity.CatalogEntryEntity;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;

public final class CatalogEntryDataAccessMapper {
    public CatalogEntry toDomain(final CatalogEntryEntity entity) {
        return CatalogEntry.builder()
                .id(entity.id())
                .bindings(entity.bindings().stream()
                        .map(binding -> CatalogBinding.builder()
                                .id(binding.id())
                                .text(binding.text())
                                .build())
                        .toList())
                .build();
    }

    public CatalogEntryEntity toEntity(final CatalogEntry entry) {
        return CatalogEntryEntity.builder()
                .id(entry.registeredId())
                .bindings(entry.bindings().stream()
                        .map(binding -> CatalogBindingEntity.builder()
                                .id(binding.bindingId())
                                .text(binding.text())
                                .build())
                        .toList())
                .build();
    }
}
