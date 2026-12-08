package demo.opportunity.domain.entity;

import demo.common.domain.entity.BaseEntity;

import java.util.Optional;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.UUID;

import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.Builder;

@Getter
@Accessors(fluent = true)
public final class OpportunityHistory extends BaseEntity<OpportunityHistoryId> {
    private final ContributionId contributionId;
    private final OpportunityId opportunityId;
    private final ProductMarketId marketId;
    private final CatalogEntryId entryId;
    private final Optional<Opportunity.State> previous;
    private final Instant capturedAt;

    @Builder
    public OpportunityHistory(final OpportunityHistoryId id, final ContributionId contributionId,
                              final OpportunityId opportunityId, final ProductMarketId marketId,
                              final CatalogEntryId entryId, final Optional<Opportunity.State> previous,
                              final Instant capturedAt) {
        super(id);
        this.contributionId = contributionId;
        this.opportunityId = opportunityId;
        this.marketId = marketId;
        this.entryId = entryId;
        this.previous = previous;
        this.capturedAt = capturedAt;
    }

    public Optional<Opportunity.State> activePrevious() {
        return previous.filter(Opportunity.State::isActive);
    }

    public static OpportunityHistory capture(
            final Opportunity current, final ContributionId contributionId, final Instant capturedAt) {
        return new OpportunityHistory(new OpportunityHistoryId(UUID.randomUUID()), contributionId, current.opportunityId(),
                current.marketId(), current.entryId(), current.state(), capturedAt);
    }
}
