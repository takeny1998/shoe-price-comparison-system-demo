package demo.product.domain.entity;

import org.jspecify.annotations.Nullable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import java.util.UUID;

@Accessors(fluent = true)
@AllArgsConstructor
public final class Product {
    @Getter
    private final ProductId id;
    @Getter
    private final ProductMarketId market;
    @Getter
    private final TradeType tradeType;
    @Getter
    private @Nullable ObservationId currentObservationId;

    public static Product initialize(final ProductMarketId market, final TradeType tradeType) {
        return new Product(new ProductId(UUID.randomUUID()), market, tradeType, null);
    }

    public void changeCurrentObservation(final ObservationId id) {
        currentObservationId = id;
    }

    public boolean isCurrent(final ObservationId id) {
        return id.equals(currentObservationId);
    }
}
