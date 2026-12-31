package demo.replacement.application.ports.input.message.listener;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Builder;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public interface ReplacementMessageListener {
    void createReplacement(@NotNull @Valid CreationRequest request);

    void onUpdateResponse(@NotNull @Valid UpdateResponse response);

    void onApprovalResponse(@NotNull @Valid ApprovalResponse response);

    @Builder
    record CreationRequest(
            @NotNull UUID flowId,

            @RequiredId ProductId productId,

            @RequiredId CollectionId collectionId,

            @Positive long revision,

            @NotBlank String marketCode,

            @NotNull TradeType tradeType,

            @RequiredId ItemId itemId,

            @NotNull @Positive BigDecimal price,

            @NotNull Instant collectedAt,

            @NotNull Instant validUntil) {
        public CreationRequest {
            if (price != null) {
                price = Money.normalize(price);
            }
        }
    }

    @Builder
    record UpdateResponse(
            @NotNull UUID sagaId,

            @RequiredId ReplacementId replacementId,

            @Nullable UUID updateId,

            @NotNull UpdateStatus status,

            @NotNull List<@NotBlank String> failures) {
        public UpdateResponse {
            if (failures != null) {
                failures = Collections.unmodifiableList(new ArrayList<>(failures));
            }
        }

        @AssertTrue(message = "시장 변경이 실패한 경우에만 사유를 한 건 이상 전달해야 합니다.")
        public boolean isFailureListConsistent() {
            if (status == null || failures == null) {
                return true;
            }

            return status == UpdateStatus.FAILED ? !failures.isEmpty() : failures.isEmpty();
        }

        @AssertTrue(message = "변경 완료 또는 취소 응답에는 변경 ID가 필요합니다.")
        public boolean isUpdateIdentityValid() {
            return status == UpdateStatus.FAILED || updateId != null;
        }
    }

    @Builder
    record ApprovalResponse(
            @NotNull UUID sagaId,

            @RequiredId ReplacementId replacementId,

            boolean approved,

            @NotNull List<@NotBlank String> failures) {
        @AssertTrue(message = "승인이 거절된 경우에만 사유를 한 건 이상 전달해야 합니다.")
        public boolean isFailureListConsistent() {
            return failures == null || approved == failures.isEmpty();
        }

        public ApprovalResponse {
            if (failures != null) {
                failures = Collections.unmodifiableList(new ArrayList<>(failures));
            }
        }
    }
}
