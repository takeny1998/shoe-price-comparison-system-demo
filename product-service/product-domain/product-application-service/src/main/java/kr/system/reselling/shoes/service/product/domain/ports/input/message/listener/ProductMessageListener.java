package kr.system.reselling.shoes.service.product.domain.ports.input.message.listener;

import org.jspecify.annotations.Nullable;

import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.ProductIntegrationStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import lombok.Builder;

public interface ProductMessageListener {

    void approveIntegration(@NotNull @Valid ProductMessageListener.@NonNull ApprovalRequest request);

    void cancelIntegration(@NotNull @Valid ProductMessageListener.@NonNull ApprovalRequest request);

    void calculateProfit(@NotNull @Valid @NonNull ProfitCalculationRequest request);

    @Builder
    record ApprovalRequest(
            @NotNull @NonNull UUID sagaId,
            @NotNull @NonNull UUID integrationId,
            @NotNull @NonNull UUID observationId,
            @NotNull @NonNull Long revision,
            @NotNull @NonNull Instant integratedAt,
            @NotNull @NonNull ProductIntegrationStatus productIntegrationStatus,
            @NotNull @NonNull Instant createdAt
    ) { }

    void onReintegrationRequest(@NonNull ReintegrationRequest request);

    record ReintegrationRequest(
            @NonNull UUID eventId,
            @NonNull UUID resolutionId,
            @NonNull String resolutionType,
            @NonNull BindingText resolutionText,
            @Nullable BrandCode brandCode,
            @NonNull ResolutionStatus status,
            @Nullable UUID articleCatalogEntryId,
            @NonNull List<UUID> sizeCatalogEntryIds,
            long candidateCount,
            long pendingCount,
            long resolvedCount,
            long unresolvedCount,
            @NonNull Instant changedAt) {
        public ReintegrationRequest(
                final @NonNull UUID eventId,
                final @NonNull UUID resolutionId,
                final @NonNull String resolutionType,
                final @NonNull BindingText resolutionText,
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
}
