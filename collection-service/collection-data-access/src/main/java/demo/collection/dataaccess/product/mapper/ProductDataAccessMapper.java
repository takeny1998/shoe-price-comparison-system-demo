package demo.collection.dataaccess.product.mapper;

import demo.collection.dataaccess.product.entity.ProductEntity;
import demo.collection.domain.entity.Product;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class ProductDataAccessMapper {
    public ProductEntity toEntity(final Product source) {
        final @Nullable CollectionId collectionId = source.collectionId();
        return ProductEntity.builder()
                .id(source.productId().value())
                .marketCode(source.marketId().marketCode())
                .marketProductCode(source.marketId().marketProductCode())
                .tradeType(source.tradeType())
                .collectionId(collectionId == null ? null : collectionId.value())
                .collectedAt(source.collectedAt())
                .build();
    }

    public Product toDomain(final ProductEntity entity) {
        final @Nullable UUID collectionId = entity.collectionId();
        return Product.builder()
                .id(new ProductId(entity.id()))
                .marketId(new ProductMarketId(entity.marketCode(), entity.marketProductCode()))
                .tradeType(entity.tradeType())
                .collectionId(collectionId == null ? null : new CollectionId(collectionId))
                .collectedAt(entity.collectedAt())
                .build();
    }
}
