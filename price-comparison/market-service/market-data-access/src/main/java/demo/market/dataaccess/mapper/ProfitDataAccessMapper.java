package demo.market.dataaccess.mapper;

import demo.market.dataaccess.entity.ProfitEntity;
import demo.market.domain.entity.Profit;

public final class ProfitDataAccessMapper {
    public ProfitEntity toEntity(final Profit profit) {
        return ProfitEntity.builder()
                .id(profit.id())
                .entryId(profit.entryId())
                .sellingMarketCode(profit.sellingMarketCode())
                .buyingMarketCode(profit.buyingMarketCode())
                .sellingProductId(profit.sellingProductId())
                .buyingProductId(profit.buyingProductId())
                .sellingUpdateId(profit.sellingUpdateId())
                .buyingUpdateId(profit.buyingUpdateId())
                .sellingPrice(profit.sellingPrice())
                .buyingPrice(profit.buyingPrice())
                .amount(profit.amount())
                .createdAt(profit.createdAt())
                .build();
    }

    public Profit toDomain(final ProfitEntity entity) {
        return Profit.builder()
                .id(entity.id())
                .entryId(entity.entryId())
                .sellingMarketCode(entity.sellingMarketCode())
                .buyingMarketCode(entity.buyingMarketCode())
                .sellingProductId(entity.sellingProductId())
                .buyingProductId(entity.buyingProductId())
                .sellingUpdateId(entity.sellingUpdateId())
                .buyingUpdateId(entity.buyingUpdateId())
                .sellingPrice(entity.sellingPrice())
                .buyingPrice(entity.buyingPrice())
                .amount(entity.amount())
                .createdAt(entity.createdAt())
                .build();
    }
}
