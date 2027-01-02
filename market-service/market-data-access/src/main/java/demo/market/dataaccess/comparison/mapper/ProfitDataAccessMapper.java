package demo.market.dataaccess.comparison.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.dataaccess.comparison.entity.ProfitEntity;
import demo.market.domain.entity.Profit;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;

import org.springframework.stereotype.Component;

@Component
public final class ProfitDataAccessMapper {
    public ProfitEntity toEntity(final Profit source) {
        return ProfitEntity.builder()
                .id(source.id().value())
                .itemId(source.itemId().value())
                .buyingUpdateId(source.buyingUpdateId().value())
                .sellingUpdateId(source.sellingUpdateId().value())
                .buyingMarketCode(source.buyingMarketCode())
                .sellingMarketCode(source.sellingMarketCode())
                .buyingPrice(source.buyingPrice().amount())
                .sellingPrice(source.sellingPrice().amount())
                .amount(source.amount().amount())
                .build();
    }

    public Profit toDomain(final ProfitEntity entity) {
        return Profit.builder()
                .id(new ProfitId(entity.id()))
                .itemId(new ItemId(entity.itemId()))
                .buyingUpdateId(new UpdateId(entity.buyingUpdateId()))
                .sellingUpdateId(new UpdateId(entity.sellingUpdateId()))
                .buyingMarketCode(entity.buyingMarketCode())
                .sellingMarketCode(entity.sellingMarketCode())
                .buyingPrice(new Money(entity.buyingPrice()))
                .sellingPrice(new Money(entity.sellingPrice()))
                .amount(new Money(entity.amount()))
                .build();
    }
}
