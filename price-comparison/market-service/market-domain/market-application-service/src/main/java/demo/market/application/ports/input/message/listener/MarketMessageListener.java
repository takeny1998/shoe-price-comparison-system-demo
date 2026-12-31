package demo.market.application.ports.input.message.listener;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface MarketMessageListener {
    void createUpdate(@NotNull @Valid UpdateRequest request);

    void cancelUpdate(@NotNull @Valid CancellationRequest request);

    void confirmUpdate(@NotNull @Valid ConfirmRequest request);

    @Builder
    record UpdateRequest(
            @NotNull UUID flowId,

            @NotNull UUID sagaId,

            @RequiredId ReplacementId replacementId,

            @RequiredId ProductId productId,

            @Positive long revision,

            @NotBlank String marketCode,

            @RequiredId ItemId itemId,

            @NotNull TradeType tradeType,

            @NotNull @Positive BigDecimal price,

            @NotNull Instant collectedAt,

            @NotNull Instant validUntil) {
        public UpdateRequest {
            if (price != null) {
                price = Money.normalize(price);
            }
        }
    }

    @Builder
    record CancellationRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @RequiredId ReplacementId replacementId) {}

    @Builder
    record ConfirmRequest(@NotNull UUID flowId, @NotNull UUID sagaId, @RequiredId ReplacementId replacementId) {}
}
