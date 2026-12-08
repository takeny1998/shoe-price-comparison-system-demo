package demo.product.dataaccess.mapper;

import demo.product.dataaccess.entity.ProductEntity;
import demo.product.domain.entity.Product;

public final class ProductDataAccessMapper {
    public ProductEntity toEntity(final Product product) {
        return ProductEntity.builder()
                .id(product.productId())
                .market(product.market())
                .tradeType(product.tradeType())
                .currentObservationId(product.currentObservationId())
                .build();
    }

    public Product toDomain(final ProductEntity entity) {
        return Product.builder()
                .id(entity.id())
                .market(entity.market())
                .tradeType(entity.tradeType())
                .currentObservationId(entity.currentObservationId())
                .build();
    }
}
