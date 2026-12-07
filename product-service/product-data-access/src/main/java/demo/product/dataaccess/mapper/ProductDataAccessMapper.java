package demo.product.dataaccess.mapper;

import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.entity.Product;
import java.util.Optional;
import lombok.Builder;

public final class ProductDataAccessMapper {
    public ProductSnapshot toSnapshot(final Product product) {
        return ProductSnapshot.builder()
                .id(product.productId())
                .market(product.market())
                .tradeType(product.tradeType())
                .currentObservationId(product.currentObservationId())
                .build();
    }

    public Product toDomain(final ProductSnapshot snapshot) {
        return Product.builder()
                .id(snapshot.id())
                .market(snapshot.market())
                .tradeType(snapshot.tradeType())
                .currentObservationId(snapshot.currentObservationId())
                .build();
    }

    @Builder
    public record ProductSnapshot(ProductId id, ProductMarketId market, TradeType tradeType,
                           Optional<ObservationId> currentObservationId) {}
}
