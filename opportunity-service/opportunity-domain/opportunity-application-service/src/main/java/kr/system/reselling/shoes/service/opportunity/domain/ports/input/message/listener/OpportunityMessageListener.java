package kr.system.reselling.shoes.service.opportunity.domain.ports.input.message.listener;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OpportunityMessageListener {

    void createContribution(@NotNull @Valid @NonNull ContributionRequest request);

    void cancelContribution(@NotNull @Valid @NonNull CancellationRequest request);

    @Builder
    record ContributionRequest(@NotNull @NonNull UUID sagaId,
                               @NotNull @NonNull UUID integrationId,
                               @NotNull @NonNull UUID observationId,
                               @NotNull @NonNull Long revision,
                               @NotNull @NonNull String marketCode,
                               @NotNull @NonNull String marketProductCode,
                               @NotNull @NonNull Instant observedAt,
                               @NotNull @NonNull Instant integratedAt,
                               @NotNull @NonNull Instant validUntil,
                               @NotNull @NonNull List<@NotNull @Valid Line> lines,
                               @NotNull @NonNull Instant createdAt) {

        @Builder
        public record Line(@NotNull @NonNull UUID articleId,
                           @NotNull @NonNull UUID sizeId,
                           @Positive @Nullable BigDecimal sellingPrice,
                           @Positive @Nullable BigDecimal buyingPrice) {

            @AssertTrue(message = "판매가 혹은 구매가 중 하나는 존재해야 합니다.")
            boolean hasAnyPrice() {
                return sellingPrice != null || buyingPrice != null;
            }
        }
    }

    void releaseProfits(@NotNull @Valid @NonNull ReleaseRequest request);

    @Builder
    record ReleaseRequest(@NotNull @NonNull UUID sagaId,
                          @NotNull @NonNull UUID integrationId) { }

    @Builder
    record CancellationRequest(@NotNull @NonNull UUID sagaId,
                               @NotNull @NonNull UUID integrationId,
                               @NotNull @NonNull UUID observationId,
                               @NotNull @NonNull Instant createdAt) { }
}
