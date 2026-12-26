package demo.collection.dataaccess.entity;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.time.Instant;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

@Builder
public record ProductEntity(ProductId id, ProductMarketId marketId, TradeType tradeType,
                            @Nullable CollectionId collectionId, @Nullable Instant collectedAt) {}
