package demo.opportunity.domain.entity;

import org.jspecify.annotations.Nullable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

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

@Accessors(fluent = true)
@AllArgsConstructor
public final class Opportunity {
    @Getter
    private final OpportunityId id;
    @Getter
    private final ProductMarketId marketId;
    @Getter
    private final CatalogEntryId entryId;
    @Getter
    private State state;

    public static Opportunity create(final ProductMarketId marketId, final CatalogEntryId entryId) {
        return new Opportunity(new OpportunityId(UUID.randomUUID()), marketId, entryId,
                new State(null, null, null, null, null, null, null, null, null));
    }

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

    public void deactivate(final Instant invalidatedAt) {
        state = new State(state.integrationId(), state.productId(), state.observationId(), state.sellingPrice(),
                state.buyingPrice(), state.authorityAt(), state.integratedAt(), state.validUntil(), invalidatedAt);
    }

    public void restore(final OpportunityHistory history, final Instant compensatedAt) {
        final State previous = history.previous();
        final State restored = previous.observationId() == null ? state : previous;
        final @Nullable Instant invalidatedAt = history.active() ? null
                : previous.invalidatedAt() == null ? compensatedAt : previous.invalidatedAt();
        state = new State(restored.integrationId(), restored.productId(), restored.observationId(), restored.sellingPrice(),
                restored.buyingPrice(), restored.authorityAt(), restored.integratedAt(), restored.validUntil(), invalidatedAt);
    }

    public record State(@Nullable IntegrationId integrationId, @Nullable ProductId productId, @Nullable ObservationId observationId,
                        @Nullable Money sellingPrice, @Nullable Money buyingPrice, @Nullable Instant authorityAt, @Nullable Instant integratedAt,
                        @Nullable Instant validUntil, @Nullable Instant invalidatedAt) {}
}
