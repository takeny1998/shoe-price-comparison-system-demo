package demo.collection.dataaccess.mapper;

import demo.collection.dataaccess.entity.ProductEntity;
import demo.collection.domain.entity.Product;

public final class ProductDataAccessMapper {
    public ProductEntity toEntity(final Product product) {
        return ProductEntity.builder()
                .id(product.productId())
                .marketId(product.marketId())
                .tradeType(product.tradeType())
                .collectionId(product.collectionId())
                .collectedAt(product.collectedAt())
                .build();
    }

    public Product toDomain(final ProductEntity entity) {
        return Product.builder()
                .id(entity.id())
                .marketId(entity.marketId())
                .tradeType(entity.tradeType())
                .collectionId(entity.collectionId())
                .collectedAt(entity.collectedAt())
                .build();
    }
}
