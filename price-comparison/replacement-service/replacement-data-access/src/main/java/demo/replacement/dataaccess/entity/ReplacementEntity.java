package demo.replacement.dataaccess.entity;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.replacement.domain.valueobject.ReplacementStatus;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

@Builder
public record ReplacementEntity(
        ReplacementId id,
        ProductId productId,
        CollectionId collectionId,
        long revision,
        String marketCode,
        TradeType tradeType,
        ItemId itemId,
        Money price,
        Instant collectedAt,
        Instant validUntil,
        Instant createdAt,
        ReplacementStatus status,
        List<String> failureMessages) {
    public ReplacementEntity {
        failureMessages = List.copyOf(failureMessages);
    }
}
