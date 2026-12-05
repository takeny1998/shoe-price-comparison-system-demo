package demo.opportunity.domain.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.OpportunityId;

import java.time.Instant;
import java.util.UUID;

public final class Opportunity {
    private final OpportunityId id;
    private final ProductMarketId marketId;
    private final CatalogEntryId entryId;
    private ObservationId observationId;
    private Money maxSellingPrice;
    private Money minBuyingPrice;
    private Instant authorityAt;
    private Instant integratedAt;
    private Instant validUntil;
    private Instant invalidatedAt;

    public Opportunity(OpportunityId id, ProductMarketId marketId, CatalogEntryId entryId, ObservationId observationId,
                       Money maxSellingPrice, Money minBuyingPrice, Instant authorityAt, Instant integratedAt,
                       Instant validUntil, Instant invalidatedAt) {
        this.id = id;
        this.marketId = marketId;
        this.entryId = entryId;
        this.observationId = observationId;
        this.maxSellingPrice = maxSellingPrice;
        this.minBuyingPrice = minBuyingPrice;
        this.authorityAt = authorityAt;
        this.integratedAt = integratedAt;
        this.validUntil = validUntil;
        this.invalidatedAt = invalidatedAt;
    }

    public static Opportunity create(ProductMarketId marketId, CatalogEntryId entryId) {
        return new Opportunity(new OpportunityId(UUID.randomUUID()), marketId, entryId, null, null, null,
                null, null, null, null);
    }

    public OpportunityId id() { return id; }
    public ProductMarketId marketId() { return marketId; }
    public CatalogEntryId entryId() { return entryId; }
    public ObservationId observationId() { return observationId; }
    public Money maxSellingPrice() { return maxSellingPrice; }
    public Money minBuyingPrice() { return minBuyingPrice; }
    public Instant authorityAt() { return authorityAt; }
    public Instant integratedAt() { return integratedAt; }
    public Instant validUntil() { return validUntil; }
    public Instant invalidatedAt() { return invalidatedAt; }

    public boolean isActive() {
        return observationId != null && invalidatedAt == null;
    }

    public boolean matches(ObservationId observation, ContributionLine line) {
        return isActive() && observationId.equals(observation)
                && java.util.Objects.equals(maxSellingPrice, line.sellingPrice())
                && java.util.Objects.equals(minBuyingPrice, line.buyingPrice()) && validUntil.equals(line.validUntil());
    }

    public void apply(ObservationId observation, Instant whenIntegrated, ContributionLine line) {
        observationId = observation;
        maxSellingPrice = line.sellingPrice();
        minBuyingPrice = line.buyingPrice();
        authorityAt = line.authorityAt();
        integratedAt = whenIntegrated;
        validUntil = line.validUntil();
        invalidatedAt = null;
    }

    public void deactivate(ObservationId observation, Instant authority, Instant whenIntegrated, Instant until, Instant at) {
        observationId = observation;
        authorityAt = authority;
        integratedAt = whenIntegrated;
        validUntil = until;
        invalidatedAt = at;
    }

    public void restore(OpportunityHistory history, Instant compensatedAt) {
        if (history.observationId() != null) {
            observationId = history.observationId();
            maxSellingPrice = history.maxSellingPrice();
            minBuyingPrice = history.minBuyingPrice();
            authorityAt = history.authorityAt();
            integratedAt = history.integratedAt();
            validUntil = history.validUntil();
        }
        invalidatedAt = history.active() ? null : (history.createdAt() == null ? compensatedAt : history.createdAt());
    }
}
