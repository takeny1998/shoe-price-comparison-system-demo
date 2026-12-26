package demo.collection.dataaccess.mapper;

import demo.collection.dataaccess.entity.CollectionEntity;
import demo.collection.domain.entity.Collection;

public final class CollectionDataAccessMapper {
    public CollectionEntity toEntity(final Collection collection) {
        return CollectionEntity.builder()
                .id(collection.id())
                .productId(collection.productId())
                .price(collection.price())
                .collectedAt(collection.collectedAt())
                .validUntil(collection.validUntil())
                .createdAt(collection.createdAt())
                .revision(collection.revision())
                .itemId(collection.itemId())
                .build();
    }

    public Collection toDomain(final CollectionEntity entity) {
        return Collection.builder()
                .id(entity.id())
                .productId(entity.productId())
                .price(entity.price())
                .collectedAt(entity.collectedAt())
                .validUntil(entity.validUntil())
                .createdAt(entity.createdAt())
                .revision(entity.revision())
                .itemId(entity.itemId())
                .build();
    }
}
