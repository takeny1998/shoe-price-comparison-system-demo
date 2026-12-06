package demo.product.domain.entity;

import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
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
    private Optional<ObservationId> currentObservationId;

    public record Draft(ProductMarketId market, TradeType tradeType) {
        public Product initialize() {
            return new Product(new ProductId(UUID.randomUUID()), market, tradeType, Optional.empty());
        }
    }

    public void changeCurrentObservation(final ObservationId id) {
        currentObservationId = Optional.of(id);
    }

    public boolean isCurrent(final ObservationId id) {
        return currentObservationId.filter(id::equals).isPresent();
    }
}
