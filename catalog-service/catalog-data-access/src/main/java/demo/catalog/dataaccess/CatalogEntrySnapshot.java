package demo.catalog.dataaccess;

import demo.common.domain.CatalogEntryId;
import java.util.List;

record CatalogEntrySnapshot(CatalogEntryId id, List<CatalogBindingSnapshot> bindings) {
    CatalogEntrySnapshot {
        bindings = List.copyOf(bindings);
    }
}
