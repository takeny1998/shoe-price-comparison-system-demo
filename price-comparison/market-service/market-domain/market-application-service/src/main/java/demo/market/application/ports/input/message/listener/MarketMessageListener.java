package demo.market.application.ports.input.message.listener;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

public interface MarketMessageListener {
    void createUpdate(@NotNull @Valid UpdateRequest request);

    void cancelUpdate(@NotNull @Valid CancellationRequest request);

    void confirmUpdate(@NotNull @Valid ConfirmRequest request);

    @Builder
    record UpdateRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @NotNull ReplacementId replacementId,
                         @NotNull ProductId productId, long revision, @NotBlank String marketCode,
                         @NotNull ItemId itemId, @NotNull TradeType tradeType, @NotNull Money price,
                         @NotNull Instant collectedAt, @NotNull Instant validUntil) {
        @AssertTrue(message = "가격은 양수여야 합니다.")
        public boolean isPricePositive() {
            return price == null || price.isPositive();
        }
    }

    @Builder
    record CancellationRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @NotNull ReplacementId replacementId) {}

    @Builder
    record ConfirmRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @NotNull ReplacementId replacementId) {}
}
