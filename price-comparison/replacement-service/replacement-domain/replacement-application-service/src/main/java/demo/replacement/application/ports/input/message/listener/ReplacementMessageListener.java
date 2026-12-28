package demo.replacement.application.ports.input.message.listener;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

public interface ReplacementMessageListener {
    void createReplacement(@NotNull @Valid CreationRequest request);

    void onUpdateCompleted(@NotNull @Valid UpdateResponse response);

    void onUpdateFailed(@NotNull @Valid UpdateResponse response);

    void onUpdateCancelled(@NotNull @Valid UpdateResponse response);

    void onReplacementApproved(@NotNull @Valid ApprovalResponse response);

    void onReplacementFailed(@NotNull @Valid ApprovalResponse response);

    @Builder
    record CreationRequest(@NotNull UUID flowId, @NotNull ProductId productId, @NotNull CollectionId collectionId, @Positive long revision,
                           @NotBlank String marketCode, @NotNull TradeType tradeType, @NotNull ItemId itemId, @NotNull Money price,
                           @NotNull Instant collectedAt, @NotNull Instant validUntil) {
        @AssertTrue(message = "교체 회차의 가격은 양수여야 합니다.")
        public boolean isPricePositive() {
            return price == null || price.isPositive();
        }

        @AssertTrue(message = "유효 시각은 수집 시각보다 늦어야 합니다.")
        public boolean isValidityPeriodOrdered() {
            return validUntil == null || collectedAt == null || validUntil.isAfter(collectedAt);
        }
    }

    record UpdateResponse(@NotNull UUID sagaId, @NotNull ReplacementId replacementId, @Nullable UUID updateId,
                          @NotNull UpdateStatus status, @NotNull List<String> failures) {
        public UpdateResponse {
            failures = List.copyOf(failures);
        }

        @AssertTrue(message = "변경 완료 또는 취소 응답에는 변경 ID가 필요합니다.")
        public boolean isUpdateIdentityValid() {
            return status == UpdateStatus.FAILED || updateId != null;
        }
    }

    record ApprovalResponse(@NotNull UUID sagaId, @NotNull ReplacementId replacementId,
                            @NotNull ReplacementApprovalStatus status, @NotNull List<String> failures) {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }
}
