package demo.opportunity.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import lombok.Builder;

public final class ProfitDataAccessMapper {
    public ProfitSnapshot toSnapshot(final Profit profit) {
        return ProfitSnapshot.builder()
                .id(profit.id())
                .entryId(profit.entryId())
                .sellingMarketId(profit.sellingMarketId())
                .buyingMarketId(profit.buyingMarketId())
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

    public Profit toDomain(final ProfitSnapshot snapshot) {
        return Profit.builder()
                .id(snapshot.id())
                .entryId(snapshot.entryId())
                .sellingMarketId(snapshot.sellingMarketId())
                .buyingMarketId(snapshot.buyingMarketId())
                .sellingProductId(snapshot.sellingProductId())
                .buyingProductId(snapshot.buyingProductId())
                .sellingObservationId(snapshot.sellingObservationId())
                .buyingObservationId(snapshot.buyingObservationId())
                .sellingPrice(snapshot.sellingPrice())
                .buyingPrice(snapshot.buyingPrice())
                .amount(snapshot.amount())
                .createdAt(snapshot.createdAt())
                .build();
    }

    @Builder
    public record ProfitSnapshot(ProfitId id, CatalogEntryId entryId, ProductMarketId sellingMarketId,
                          ProductMarketId buyingMarketId, ProductId sellingProductId, ProductId buyingProductId,
                          ObservationId sellingObservationId, ObservationId buyingObservationId,
                          Money sellingPrice, Money buyingPrice, Money amount, Instant createdAt) {}
}
