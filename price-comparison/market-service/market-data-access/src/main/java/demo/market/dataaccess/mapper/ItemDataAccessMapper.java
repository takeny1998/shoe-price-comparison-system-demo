package demo.market.dataaccess.mapper;

import demo.market.dataaccess.entity.ItemEntity;
import demo.market.domain.entity.Item;
import demo.market.domain.valueobject.MarketItemId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ItemId;
import demo.market.domain.valueobject.UpdateId;
import demo.common.domain.valueobject.Money;

public final class ItemDataAccessMapper {
    public ItemEntity toEntity(final Item source) {
        return ItemEntity.builder()
                .id(source.id().value())
                .productId(source.productId().value())
                .itemId(source.itemId().value())
                .marketCode(source.marketCode())
                .tradeType(source.tradeType())
                .updateId(source.updateId().value())
                .price(source.price().amount())
                .revision(source.revision())
                .collectedAt(source.collectedAt())
                .validUntil(source.validUntil())
                .active(source.active())
                .build();
    }

    public Item toDomain(final ItemEntity entity) {
        return Item.builder()
                .id(new MarketItemId(entity.id()))
                .productId(new ProductId(entity.productId()))
                .itemId(new ItemId(entity.itemId()))
                .marketCode(entity.marketCode())
                .tradeType(entity.tradeType())
                .updateId(new UpdateId(entity.updateId()))
                .price(new Money(entity.price()))
                .revision(entity.revision())
                .collectedAt(entity.collectedAt())
                .validUntil(entity.validUntil())
                .active(entity.active())
                .build();
    }
}
