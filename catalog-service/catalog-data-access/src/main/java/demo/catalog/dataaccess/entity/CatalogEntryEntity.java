package demo.catalog.dataaccess.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import java.util.List;
import lombok.Builder;

@Builder
public record CatalogEntryEntity(
        CatalogEntryId id,
        List<CatalogBindingEntity> bindings) {
    public CatalogEntryEntity {
        bindings = List.copyOf(bindings);
    }
}
