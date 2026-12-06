package demo.product.dataaccess;

import org.jspecify.annotations.Nullable;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.domain.entity.Product;

final class ProductDataAccessMapper {
    ProductSnapshot toSnapshot(final Product product) {
        return new ProductSnapshot(product.id(), product.market(), product.tradeType(),
                product.currentObservationId());
    }

    Product toDomain(final ProductSnapshot snapshot) {
        return new Product(snapshot.id(), snapshot.market(), snapshot.tradeType(), snapshot.currentObservationId());
    }
}

record ProductSnapshot(ProductId id, ProductMarketId market, TradeType tradeType,
                       @Nullable ObservationId currentObservationId) {}
