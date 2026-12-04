package kr.system.reselling.shoes.service.catalog.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
public final class CatalogBindingsTransferredEvent extends DomainEvent<CatalogEntry> {

    private final List<ResolutionId> changedResolutionIds;

    @Builder
    public CatalogBindingsTransferredEvent(
            final @NonNull CatalogEntry catalogEntry,
            final @NonNull Instant createdAt,
            final @NonNull List<ResolutionId> changedResolutionIds) {
        super(catalogEntry, createdAt);
        this.changedResolutionIds = List.copyOf(changedResolutionIds);
    }

    public CatalogEntry getCatalogEntry() {
        return getAggregateRoot();
    }
}
