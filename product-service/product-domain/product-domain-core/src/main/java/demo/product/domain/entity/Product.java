package demo.product.domain.entity;

import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import java.util.UUID;

public final class Product {
    private final ProductId id;
    private final ProductMarketId market;
    private final TradeType tradeType;
    private ObservationId currentObservationId;

    public Product(final ProductId id, final ProductMarketId market, final TradeType tradeType,
                   final ObservationId currentObservationId) {
        this.id = id;
        this.market = market;
        this.tradeType = tradeType;
        this.currentObservationId = currentObservationId;
    }

    public static Product initialize(final ProductMarketId market, final TradeType tradeType) {
        return new Product(new ProductId(UUID.randomUUID()), market, tradeType, null);
    }

    public ProductId id() { return id; }
    public ProductMarketId market() { return market; }
    public TradeType tradeType() { return tradeType; }
    public ObservationId currentObservationId() { return currentObservationId; }

    public void changeCurrentObservation(final ObservationId id) {
        currentObservationId = id;
    }

    public boolean isCurrent(final ObservationId id) {
        return id.equals(currentObservationId);
    }
}
