package demo.market.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
import lombok.Builder;

@Builder
public record ItemEntity(MarketItemId id, ProductId productId, ItemId itemId, String marketCode, TradeType tradeType,
                         UpdateId updateId, Money price, long revision, Instant collectedAt, Instant validUntil, boolean active) {}
