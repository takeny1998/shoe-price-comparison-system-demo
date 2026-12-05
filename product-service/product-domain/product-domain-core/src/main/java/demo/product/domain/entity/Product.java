package demo.product.domain.entity;

import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.valueobject.ProductId;

import java.util.UUID;

public record Product(ProductId id, ProductMarketId marketId, TradeType tradeType, ObservationId currentObservationId) {
    public static Product initialize(ProductMarketId marketId, TradeType tradeType) {
        return new Product(new ProductId(UUID.randomUUID()), marketId, tradeType, null);
    }

    public void requireTradeType(TradeType requested) {
        if (tradeType != requested) {
            throw new IllegalArgumentException("기존 시장 상품의 거래 방향이 다릅니다.");
        }
    }

    public Product changeCurrentObservation(ObservationId observationId) {
        return new Product(id, marketId, tradeType, observationId);
    }

    public boolean isCurrent(ObservationId observationId) {
        return observationId.equals(currentObservationId);
    }
}
