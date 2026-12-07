package demo.opportunity.domain.entity;

import demo.common.domain.entity.BaseEntity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import java.util.UUID;

import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.Builder;

@Getter
@Accessors(fluent = true)
public final class Profit extends BaseEntity<ProfitId> {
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

    @Builder
    public Profit(final ProfitId id, final CatalogEntryId entryId, final ProductMarketId sellingMarketId,
                  final ProductMarketId buyingMarketId, final ProductId sellingProductId,
                  final ProductId buyingProductId, final ObservationId sellingObservationId,
                  final ObservationId buyingObservationId, final Money sellingPrice, final Money buyingPrice,
                  final Money amount, final Instant createdAt) {
        super(id);
        this.entryId = entryId;
        this.sellingMarketId = sellingMarketId;
        this.buyingMarketId = buyingMarketId;
        this.sellingProductId = sellingProductId;
        this.buyingProductId = buyingProductId;
        this.sellingObservationId = sellingObservationId;
        this.buyingObservationId = buyingObservationId;
        this.sellingPrice = sellingPrice;
        this.buyingPrice = buyingPrice;
        this.amount = amount;
        this.createdAt = createdAt;
    }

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
