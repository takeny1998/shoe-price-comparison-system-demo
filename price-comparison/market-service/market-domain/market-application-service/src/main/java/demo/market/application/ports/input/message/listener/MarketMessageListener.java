package demo.market.application.ports.input.message.listener;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

public interface MarketMessageListener {
    void createUpdate(@NotNull @Valid UpdateRequest request);

    void cancelUpdate(@NotNull @Valid CancellationRequest request);

    void confirmUpdate(@NotNull @Valid ConfirmRequest request);

    @Builder
    record UpdateRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @RequiredId ReplacementId replacementId,
                         @RequiredId ProductId productId, @Positive long revision, @NotBlank String marketCode,
                         @RequiredId ItemId itemId, @NotNull TradeType tradeType, @NotNull Money price,
                         @NotNull Instant collectedAt, @NotNull Instant validUntil) {
        @AssertTrue(message = "가격은 양수여야 합니다.")
        public boolean isPricePositive() {
            return price == null || price.isPositive();
        }

        @AssertTrue(message = "유효 시각은 수집 시각보다 늦어야 합니다.")
        public boolean isValidityPeriodOrdered() {
            return validUntil == null || collectedAt == null || validUntil.isAfter(collectedAt);
        }
    }

    @Builder
    record CancellationRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @RequiredId ReplacementId replacementId) {}

    @Builder
    record ConfirmRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @RequiredId ReplacementId replacementId) {}
}
