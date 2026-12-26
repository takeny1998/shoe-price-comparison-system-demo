package demo.market.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;

public record UpdateItemEmbeddable(ItemId itemId, TradeType tradeType, Money price) {}
