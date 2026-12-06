package demo.catalog.domain.event;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.CatalogEntryId;
import java.time.Instant;
import java.util.List;

public record CatalogBindingsTransferredEvent(
        CatalogEntryId sourceId, CatalogEntryId targetId, List<CatalogBindingId> moved, Instant createdAt) {
    public CatalogBindingsTransferredEvent {
        moved = List.copyOf(moved);
    }
}
