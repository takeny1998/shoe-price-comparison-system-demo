package demo.collection.application.ports.input.service;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Builder;

import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface CollectionApplicationService {
    CollectionReceipt collect(@NotNull @Valid CollectionCommand command);

    void updateItem(@NotNull @Valid UpdateItemCommand command);

    Optional<CollectionFindResult> findCollection(@RequiredId CollectionId id);

    @Builder(toBuilder = true)
    record CollectionCommand(
            @NotNull UUID flowId,

            @RequiredId CollectionId collectionId,

            @NotBlank String marketCode,

            @NotBlank String marketProductCode,

            @NotNull TradeType tradeType,

            @NotNull @Positive BigDecimal price,

            @NotNull Instant collectedAt,

            @NotNull Instant validUntil) {
        public CollectionCommand {
            if (price != null) {
                price = Money.normalize(price);
            }
        }
    }

    @Builder
    record UpdateItemCommand(@NotNull UUID flowId, @RequiredId CollectionId collectionId, @RequiredId ItemId itemId) {}

    @Builder
    record CollectionReceipt(ProductId productId, CollectionId collectionId) {}

    @Builder
    record CollectionFindResult(
            ProductId productId,

            CollectionId collectionId,

            Money price,

            Instant collectedAt,

            Instant validUntil,

            long revision,

            @Nullable ItemId itemId) {}
}
