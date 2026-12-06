package demo.opportunity.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Profit;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;

public final class ProfitDataAccessMapper {
    public ProfitSnapshot toSnapshot(final Profit profit) {
        return new ProfitSnapshot(profit.id(), profit.entryId(), profit.sellingMarketId(), profit.buyingMarketId(),
                profit.sellingProductId(), profit.buyingProductId(), profit.sellingObservationId(),
                profit.buyingObservationId(), profit.sellingPrice(), profit.buyingPrice(), profit.amount(), profit.createdAt());
    }

    public Profit toDomain(final ProfitSnapshot snapshot) {
        return new Profit(snapshot.id(), snapshot.entryId(), snapshot.sellingMarketId(), snapshot.buyingMarketId(),
                snapshot.sellingProductId(), snapshot.buyingProductId(), snapshot.sellingObservationId(),
                snapshot.buyingObservationId(), snapshot.sellingPrice(), snapshot.buyingPrice(), snapshot.amount(),
                snapshot.createdAt());
    }

    public record ProfitSnapshot(ProfitId id, CatalogEntryId entryId, ProductMarketId sellingMarketId,
                          ProductMarketId buyingMarketId, ProductId sellingProductId, ProductId buyingProductId,
                          ObservationId sellingObservationId, ObservationId buyingObservationId,
                          Money sellingPrice, Money buyingPrice, Money amount, Instant createdAt) {}
}
