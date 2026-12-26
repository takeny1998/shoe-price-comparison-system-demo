package demo.opportunity.dataaccess.mapper;

import demo.opportunity.dataaccess.entity.ProfitEntity;
import demo.opportunity.domain.entity.Profit;

public final class ProfitDataAccessMapper {
    public ProfitEntity toEntity(final Profit profit) {
        return ProfitEntity.builder()
                .id(profit.id())
                .entryId(profit.entryId())
                .sellingMarketCode(profit.sellingMarketCode())
                .buyingMarketCode(profit.buyingMarketCode())
                .sellingProductId(profit.sellingProductId())
                .buyingProductId(profit.buyingProductId())
                .sellingObservationId(profit.sellingObservationId())
                .buyingObservationId(profit.buyingObservationId())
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
                .sellingObservationId(entity.sellingObservationId())
                .buyingObservationId(entity.buyingObservationId())
                .sellingPrice(entity.sellingPrice())
                .buyingPrice(entity.buyingPrice())
                .amount(entity.amount())
                .createdAt(entity.createdAt())
                .build();
    }
}
