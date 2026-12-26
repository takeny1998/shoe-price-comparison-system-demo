package demo.market.dataaccess.mapper;

import demo.market.dataaccess.entity.ProfitEntity;
import demo.market.domain.entity.Profit;

public final class ProfitDataAccessMapper {
    public ProfitEntity toEntity(final Profit profit) {
        return ProfitEntity.builder().id(profit.id()).itemId(profit.itemId())
                .buyingUpdateId(profit.buyingUpdateId()).sellingUpdateId(profit.sellingUpdateId())
                .buyingMarketCode(profit.buyingMarketCode()).sellingMarketCode(profit.sellingMarketCode())
                .buyingPrice(profit.buyingPrice()).sellingPrice(profit.sellingPrice()).amount(profit.amount()).build();
    }

    public Profit toDomain(final ProfitEntity entity) {
        return Profit.builder().id(entity.id()).itemId(entity.itemId())
                .buyingUpdateId(entity.buyingUpdateId()).sellingUpdateId(entity.sellingUpdateId())
                .buyingMarketCode(entity.buyingMarketCode()).sellingMarketCode(entity.sellingMarketCode())
                .buyingPrice(entity.buyingPrice()).sellingPrice(entity.sellingPrice()).amount(entity.amount()).build();
    }
}
