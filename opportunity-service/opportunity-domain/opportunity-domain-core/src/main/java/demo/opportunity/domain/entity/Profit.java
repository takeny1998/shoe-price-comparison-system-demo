package demo.opportunity.domain.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import java.util.UUID;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class Profit {
    @EqualsAndHashCode.Include
    private final ProfitId id;
    private final CatalogEntryId entryId;
    private final ProductMarketId sellingMarketId;
    private final ProductMarketId buyingMarketId;
    private final ProductId sellingProductId;
    private final ProductId buyingProductId;
    private final ObservationId sellingObservationId;
    private final ObservationId buyingObservationId;
    private final Money sellingPrice;
    private final Money buyingPrice;
    private final Money amount;
    private final Instant createdAt;

    public static Profit create(final Opportunity selling, final Opportunity buying,
                                final Opportunity.State sellingState, final Opportunity.State buyingState,
                                final Money sellingPrice, final Money buyingPrice,
                                final Money amount, final Instant createdAt) {
        return new Profit(new ProfitId(UUID.randomUUID()), selling.entryId(), selling.marketId(), buying.marketId(),
                sellingState.productId(), buyingState.productId(),
                sellingState.observationId(), buyingState.observationId(),
                sellingPrice, buyingPrice, amount, createdAt);
    }
}
