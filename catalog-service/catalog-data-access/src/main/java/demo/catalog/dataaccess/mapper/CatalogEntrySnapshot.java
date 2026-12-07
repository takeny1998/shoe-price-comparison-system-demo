package demo.catalog.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import java.util.List;
import lombok.Builder;

@Builder
public record CatalogEntrySnapshot(CatalogEntryId id, List<CatalogBindingSnapshot> bindings) {
    public CatalogEntrySnapshot {
        bindings = List.copyOf(bindings);
    }
}
