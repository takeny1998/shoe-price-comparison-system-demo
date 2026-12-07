package demo.catalog.domain.event;

import lombok.Builder;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.event.DomainEvent;
import java.time.Instant;
import java.util.List;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class CatalogEntryRegisteredEvent extends DomainEvent<CatalogEntry> {
    private final List<CatalogBinding> added;

    @Builder
    public CatalogEntryRegisteredEvent(final CatalogEntry entry, final List<CatalogBinding> added, final Instant createdAt) {
        super(entry, createdAt);
        this.added = List.copyOf(added);
    }

    public CatalogEntry entry() {
        return aggregateRoot();
    }
}
