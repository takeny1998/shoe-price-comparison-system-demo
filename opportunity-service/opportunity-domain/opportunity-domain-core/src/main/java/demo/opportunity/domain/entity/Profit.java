package demo.opportunity.domain.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ProfitId;

import java.time.Instant;
import java.util.UUID;

public record Profit(ProfitId id, ContributionId contributionId, CatalogEntryId entryId,
                     ProductMarketId sellingMarketId, ProductMarketId buyingMarketId,
                     ObservationId sellingObservationId, ObservationId buyingObservationId,
                     Money sellingPrice, Money buyingPrice, Money amount, Instant createdAt) {
    public static Profit create(ContributionId contribution, Opportunity sell, Opportunity buy, Money amount, Instant at) {
        return new Profit(new ProfitId(UUID.randomUUID()), contribution, buy.entryId(), sell.marketId(), buy.marketId(),
                sell.observationId(), buy.observationId(), sell.maxSellingPrice(), buy.minBuyingPrice(), amount, at);
    }
}
