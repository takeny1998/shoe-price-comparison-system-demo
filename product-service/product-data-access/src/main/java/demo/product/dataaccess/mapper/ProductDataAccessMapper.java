package demo.product.dataaccess.mapper;

import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.entity.Product;
import java.util.Optional;

public final class ProductDataAccessMapper {
    public ProductSnapshot toSnapshot(final Product product) {
        return new ProductSnapshot(product.id(), product.market(), product.tradeType(),
                product.currentObservationId());
    }

    public Product toDomain(final ProductSnapshot snapshot) {
        return new Product(snapshot.id(), snapshot.market(), snapshot.tradeType(), snapshot.currentObservationId());
    }

    public record ProductSnapshot(ProductId id, ProductMarketId market, TradeType tradeType,
                           Optional<ObservationId> currentObservationId) {}
}
