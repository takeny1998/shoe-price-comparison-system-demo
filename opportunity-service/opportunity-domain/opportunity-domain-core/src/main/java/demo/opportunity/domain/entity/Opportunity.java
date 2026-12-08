package demo.opportunity.domain.entity;

import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.exception.OpportunityDomainException;
import org.jspecify.annotations.Nullable;
import demo.common.domain.entity.BaseEntity;

import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class Opportunity extends BaseEntity<@Nullable OpportunityId> {
    @Getter
    private final ProductMarketId marketId;
    @Getter
    private final CatalogEntryId entryId;
    @Getter
    private Optional<State> state;

    @Builder
    public Opportunity(final @Nullable OpportunityId id, final ProductMarketId marketId, final CatalogEntryId entryId,
                       final Optional<State> state) {
        super(id);
        this.marketId = marketId;
        this.entryId = entryId;
        this.state = state;
    }

    public void initializeIdentityIfAbsent() {
        if (id() == null) {
            setId(new OpportunityId(UUID.randomUUID()));
        }
    }

    public OpportunityId opportunityId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new OpportunityDomainException("초기화된 Opportunity ID가 필요합니다."));
    }

    public OpportunityHistory constructHistory(
            final ContributionId contributionId, final Instant capturedAt) {
        return OpportunityHistory.builder()
                .id(new OpportunityHistoryId(UUID.randomUUID()))
                .contributionId(contributionId)
                .opportunityId(opportunityId())
                .marketId(marketId)
                .entryId(entryId)
                .previous(state)
                .capturedAt(capturedAt)
                .build();
    }

    public boolean isActive() {
        return activeState().isPresent();
    }

    public Optional<State> activeState() {
        return state.filter(State::isActive);
    }

    public void apply(final IntegrationId integrationId, final ProductId productId, final ObservationId observationId,
                      final Instant integratedAt, final ContributionLine line) {
        state = Optional.of(new State(integrationId, productId, observationId, line.sellingPrice(), line.buyingPrice(),
                line.authorityAt(), integratedAt, line.validUntil(), Optional.empty()));
    }

    public void deactivate(final IntegrationId integrationId, final ProductId productId,
                           final ObservationId observationId, final Instant authorityAt, final Instant integratedAt,
                           final Instant validUntil, final Instant now) {
        state = state.map(previous -> new State(integrationId, productId, observationId, previous.sellingPrice(),
                previous.buyingPrice(), authorityAt, integratedAt, validUntil, Optional.of(now)));
    }

    public void deactivate(final Instant invalidatedAt) {
        state = state.map(applied -> applied.withInvalidatedAt(invalidatedAt));
    }

    public void restore(final OpportunityHistory history, final Instant compensatedAt) {
        state = history.previous().or(() -> state.map(applied -> applied.withInvalidatedAt(compensatedAt)));
    }

    @Builder
    public record State(IntegrationId integrationId, ProductId productId, ObservationId observationId,
                        Optional<Money> sellingPrice, Optional<Money> buyingPrice, Instant authorityAt,
                        Instant integratedAt, Instant validUntil, Optional<Instant> invalidatedAt) {
        public boolean isActive() {
            return invalidatedAt.isEmpty();
        }

        private State withInvalidatedAt(final Instant invalidation) {
            return new State(integrationId, productId, observationId, sellingPrice, buyingPrice,
                    authorityAt, integratedAt, validUntil, Optional.of(invalidation));
        }
    }
}
