package demo.collection.application.ports.input.service;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import jakarta.validation.constraints.AssertTrue;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

public interface CollectionApplicationService {
    CollectionReceipt collect(CollectionCommand command);

    void updateItem(UpdateItemCommand command);

    Optional<CollectionFindResult> findCollection(CollectionId id);

    record CollectionCommand(UUID flowId, CollectionId collectionId, ProductMarketId marketId,
                             TradeType tradeType, Money price, Instant collectedAt, Instant validUntil) {
        @AssertTrue(message = "수집 가격은 양수여야 합니다.")
        public boolean isPricePositive() {
            return price.isPositive();
        }

        @AssertTrue(message = "유효 시각은 수집 시각보다 늦어야 합니다.")
        public boolean isValidityPeriodOrdered() {
            return validUntil.isAfter(collectedAt);
        }
    }

    record UpdateItemCommand(UUID flowId, CollectionId collectionId, ItemId itemId) {}

    @Builder
    record CollectionReceipt(ProductId productId, CollectionId collectionId) {}

    @Builder
    record CollectionFindResult(ProductId productId, CollectionId collectionId, Money price,
                                Instant collectedAt, Instant validUntil, long revision, @Nullable ItemId itemId) {}
}
