package demo.market.domain.valueobject;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;

import lombok.Builder;

@Builder
public record UpdateItem(ItemId itemId, TradeType tradeType, Money price) {}
