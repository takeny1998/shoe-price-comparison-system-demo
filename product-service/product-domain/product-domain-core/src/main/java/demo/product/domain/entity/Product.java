package demo.product.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class Product extends AggregateRoot<ProductId> {
    @Getter
    private final ProductMarketId market;
    @Getter
    private final TradeType tradeType;
    @Getter
    private Optional<ObservationId> currentObservationId;

    @Builder
    public Product(final ProductId id, final ProductMarketId market, final TradeType tradeType,
                   final Optional<ObservationId> currentObservationId) {
        super(id);
        this.market = market;
        this.tradeType = tradeType;
        this.currentObservationId = currentObservationId;
    }

    @Builder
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
