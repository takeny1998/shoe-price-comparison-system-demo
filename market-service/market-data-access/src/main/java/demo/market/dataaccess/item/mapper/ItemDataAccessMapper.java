package demo.market.dataaccess.item.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.market.dataaccess.item.entity.ItemEntity;
import demo.market.domain.entity.Item;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.UpdateId;

import org.springframework.stereotype.Component;

@Component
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
                .collectedAt(source.period().collectedAt())
                .validUntil(source.period().validUntil())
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
                .period(new PriceValidityPeriod(entity.collectedAt(), entity.validUntil()))
                .active(entity.active())
                .build();
    }
}
