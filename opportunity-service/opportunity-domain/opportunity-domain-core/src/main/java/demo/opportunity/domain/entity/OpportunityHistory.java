package demo.opportunity.domain.entity;

import java.util.Optional;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.UUID;

public record OpportunityHistory(OpportunityHistoryId id, ContributionId contributionId, OpportunityId opportunityId,
                                 ProductMarketId marketId, CatalogEntryId entryId, Optional<Opportunity.State> previous, Instant capturedAt) {
    public Optional<Opportunity.State> activePrevious() {
        return previous.filter(Opportunity.State::isActive);
    }

    public static OpportunityHistory capture(
            final Opportunity current, final ContributionId contributionId, final Instant capturedAt) {
        return new OpportunityHistory(new OpportunityHistoryId(UUID.randomUUID()), contributionId, current.id(),
                current.marketId(), current.entryId(), current.state(), capturedAt);
    }
}
