package demo.collection.dataaccess.entity;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

@Builder
public record CollectionEntity(CollectionId id, ProductId productId, Money price, Instant collectedAt,
                               Instant validUntil, Instant createdAt, long revision, @Nullable ItemId itemId) {}
