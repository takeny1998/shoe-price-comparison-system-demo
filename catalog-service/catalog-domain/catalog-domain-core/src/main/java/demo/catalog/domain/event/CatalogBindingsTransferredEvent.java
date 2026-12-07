package demo.catalog.domain.event;

import lombok.Builder;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.event.DomainEvent;
import demo.common.domain.valueobject.CatalogEntryId;
import java.time.Instant;
import java.util.List;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class CatalogBindingsTransferredEvent extends DomainEvent<CatalogEntry> {
    private final CatalogEntryId sourceId;
    private final List<CatalogBindingId> moved;

    @Builder
    public CatalogBindingsTransferredEvent(final CatalogEntryId sourceId, final CatalogEntry target,
                                           final List<CatalogBindingId> moved, final Instant createdAt) {
        super(target, createdAt);
        this.sourceId = sourceId;
        this.moved = List.copyOf(moved);
    }

    public CatalogEntryId targetId() {
        return aggregateRoot().registeredId();
    }
}
