package demo.collection.dataaccess.mapper;

import demo.collection.dataaccess.entity.CollectionEntity;
import demo.collection.domain.entity.Collection;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ItemId;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public final class CollectionDataAccessMapper {
    public CollectionEntity toEntity(final Collection source) {
        final @Nullable ItemId itemId = source.itemId();
        return CollectionEntity.builder()
                .id(source.id().value())
                .productId(source.productId().value())
                .price(source.price().amount())
                .collectedAt(source.collectedAt())
                .validUntil(source.validUntil())
                .createdAt(source.createdAt())
                .revision(source.revision())
                .itemId(itemId == null ? null : itemId.value())
                .build();
    }

    public Collection toDomain(final CollectionEntity entity) {
        final @Nullable UUID itemId = entity.itemId();
        return Collection.builder()
                .id(new CollectionId(entity.id()))
                .productId(new ProductId(entity.productId()))
                .price(new Money(entity.price()))
                .collectedAt(entity.collectedAt())
                .validUntil(entity.validUntil())
                .createdAt(entity.createdAt())
                .revision(entity.revision())
                .itemId(itemId == null ? null : new ItemId(itemId))
                .build();
    }
}
