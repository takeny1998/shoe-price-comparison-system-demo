package demo.opportunity.domain.entity;

import java.util.Objects;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import java.util.UUID;

public record Profit(ProfitId id, CatalogEntryId entryId, ProductMarketId sellingMarketId,
                     ProductMarketId buyingMarketId, ProductId sellingProductId, ProductId buyingProductId,
                     ObservationId sellingObservationId, ObservationId buyingObservationId,
                     Money sellingPrice, Money buyingPrice, Money amount, Instant createdAt) {
    public static Profit create(final Opportunity selling, final Opportunity buying,
                                final Money sellingPrice, final Money buyingPrice,
                                final Money amount, final Instant createdAt) {
        return new Profit(new ProfitId(UUID.randomUUID()), selling.entryId(), selling.marketId(), buying.marketId(),
                Objects.requireNonNull(selling.state().productId()), Objects.requireNonNull(buying.state().productId()),
                Objects.requireNonNull(selling.state().observationId()),
                Objects.requireNonNull(buying.state().observationId()),
                sellingPrice, buyingPrice, amount, createdAt);
    }
}
