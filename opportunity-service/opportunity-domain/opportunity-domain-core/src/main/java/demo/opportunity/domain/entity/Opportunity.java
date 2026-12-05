package demo.opportunity.domain.entity;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.UUID;

public final class Opportunity {
    private final OpportunityId id;
    private final ProductMarketId marketId;
    private final CatalogEntryId entryId;
    private State state;

    public Opportunity(final OpportunityId id, final ProductMarketId marketId, final CatalogEntryId entryId,
                       final State state) {
        this.id = id;
        this.marketId = marketId;
        this.entryId = entryId;
        this.state = state;
    }

    public static Opportunity create(final ProductMarketId marketId, final CatalogEntryId entryId) {
        return new Opportunity(new OpportunityId(UUID.randomUUID()), marketId, entryId,
                new State(null, null, null, null, null, null, null, null, null));
    }

    public OpportunityId id() { return id; }
    public ProductMarketId marketId() { return marketId; }
    public CatalogEntryId entryId() { return entryId; }
    public State state() { return state; }

    public boolean isActive() {
        return state.observationId() != null && state.invalidatedAt() == null;
    }

    public void apply(final IntegrationId integrationId, final ProductId productId, final ObservationId observationId,
                      final Instant integratedAt, final ContributionLine line) {
        state = new State(integrationId, productId, observationId, line.sellingPrice(), line.buyingPrice(),
                line.authorityAt(), integratedAt, line.validUntil(), null);
    }

    public void deactivate(final IntegrationId integrationId, final ProductId productId,
                           final ObservationId observationId, final Instant authorityAt, final Instant integratedAt,
                           final Instant validUntil, final Instant now) {
        state = new State(integrationId, productId, observationId, state.sellingPrice(), state.buyingPrice(),
                authorityAt, integratedAt, validUntil, now);
    }

    public void restore(final OpportunityHistory history, final Instant compensatedAt) {
        final State previous = history.previous();
        final State restored = previous.observationId() == null ? state : previous;
        final Instant invalidatedAt = history.active() ? null
                : previous.invalidatedAt() == null ? compensatedAt : previous.invalidatedAt();
        state = new State(restored.integrationId(), restored.productId(), restored.observationId(), restored.sellingPrice(),
                restored.buyingPrice(), restored.authorityAt(), restored.integratedAt(), restored.validUntil(), invalidatedAt);
    }

    public record State(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        Money sellingPrice, Money buyingPrice, Instant authorityAt, Instant integratedAt,
                        Instant validUntil, Instant invalidatedAt) {}
}
