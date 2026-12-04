package kr.system.reselling.shoes.service.catalog.domain.outbox.model.product;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ResolutionEventPayload(
        @NonNull UUID eventId,
        @NonNull UUID resolutionId,
        @NonNull String resolutionType,
        @NonNull String resolutionText,
        @Nullable BrandCode brandCode,
        @NonNull ResolutionStatus status,
        @Nullable UUID articleCatalogEntryId,
        @NonNull List<UUID> sizeCatalogEntryIds,
        long candidateCount,
        long pendingCount,
        long resolvedCount,
        long unresolvedCount,
        @NonNull Instant changedAt) {

    public ResolutionEventPayload(
            final @NonNull UUID eventId,
            final @NonNull UUID resolutionId,
            final @NonNull String resolutionType,
            final @NonNull String resolutionText,
            final @Nullable BrandCode brandCode,
            final @NonNull ResolutionStatus status,
            final @Nullable UUID articleCatalogEntryId,
            final @NonNull List<UUID> sizeCatalogEntryIds,
            final long candidateCount,
            final long pendingCount,
            final long resolvedCount,
            final long unresolvedCount,
            final @NonNull Instant changedAt) {
        this.eventId = eventId;
        this.resolutionId = resolutionId;
        this.resolutionType = resolutionType;
        this.resolutionText = resolutionText;
        this.brandCode = brandCode;
        this.status = status;
        this.articleCatalogEntryId = articleCatalogEntryId;
        this.sizeCatalogEntryIds = List.copyOf(sizeCatalogEntryIds);
        this.candidateCount = candidateCount;
        this.pendingCount = pendingCount;
        this.resolvedCount = resolvedCount;
        this.unresolvedCount = unresolvedCount;
        this.changedAt = changedAt;
    }
}
