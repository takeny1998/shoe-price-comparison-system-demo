package demo.opportunity.domain.entity;

import demo.common.domain.entity.BaseEntity;

import java.util.Optional;
import demo.common.domain.valueobject.ItemId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;

import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.Builder;

@Getter
@Accessors(fluent = true)
public final class OpportunityHistory extends BaseEntity<OpportunityHistoryId> {
    private final ContributionId contributionId;
    private final OpportunityId opportunityId;
    private final String marketCode;
    private final ItemId entryId;
    private final Optional<Opportunity.State> previous;
    private final Instant capturedAt;

    @Builder
    public OpportunityHistory(final OpportunityHistoryId id, final ContributionId contributionId,
                              final OpportunityId opportunityId, final String marketCode,
                              final ItemId entryId, final Optional<Opportunity.State> previous,
                              final Instant capturedAt) {
        super(id);
        this.contributionId = contributionId;
        this.opportunityId = opportunityId;
        this.marketCode = marketCode;
        this.entryId = entryId;
        this.previous = previous;
        this.capturedAt = capturedAt;
    }

    public Optional<Opportunity.State> activePrevious() {
        return previous.filter(Opportunity.State::isActive);
    }
}
