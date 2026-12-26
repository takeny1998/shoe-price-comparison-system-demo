package demo.market.dataaccess.mapper;

import demo.market.dataaccess.entity.ItemEntity;
import demo.market.domain.entity.Item;

public final class ItemDataAccessMapper {
    public ItemEntity toEntity(final Item item) {
        return ItemEntity.builder().id(item.id()).productId(item.productId()).itemId(item.itemId())
                .marketCode(item.marketCode()).tradeType(item.tradeType()).updateId(item.updateId()).price(item.price())
                .revision(item.revision()).collectedAt(item.collectedAt()).validUntil(item.validUntil()).active(item.active()).build();
    }

    public Item toDomain(final ItemEntity entity) {
        return Item.builder().id(entity.id()).productId(entity.productId()).itemId(entity.itemId())
                .marketCode(entity.marketCode()).tradeType(entity.tradeType()).updateId(entity.updateId()).price(entity.price())
                .revision(entity.revision()).collectedAt(entity.collectedAt()).validUntil(entity.validUntil()).active(entity.active()).build();
    }
}
