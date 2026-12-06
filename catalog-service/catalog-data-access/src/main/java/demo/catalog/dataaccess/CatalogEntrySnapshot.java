package demo.catalog.dataaccess;

import demo.common.domain.valueobject.CatalogEntryId;
import java.util.List;

record CatalogEntrySnapshot(CatalogEntryId id, List<CatalogBindingSnapshot> bindings) {
    CatalogEntrySnapshot {
        bindings = List.copyOf(bindings);
    }
}
