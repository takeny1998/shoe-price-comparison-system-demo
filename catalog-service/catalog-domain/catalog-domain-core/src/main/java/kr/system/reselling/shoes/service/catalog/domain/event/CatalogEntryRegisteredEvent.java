package kr.system.reselling.shoes.service.catalog.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
public final class CatalogEntryRegisteredEvent extends DomainEvent<CatalogEntry> {

    private final List<CatalogBinding> addedBindings;

    @Builder
    public CatalogEntryRegisteredEvent(
            final @NonNull CatalogEntry catalogEntry,
            final @NonNull List<CatalogBinding> addedBindings,
            final @NonNull Instant createdAt) {
        super(catalogEntry, createdAt);
        this.addedBindings = List.copyOf(addedBindings);
    }

    public CatalogEntry getCatalogEntry() {
        return getAggregateRoot();
    }
}
