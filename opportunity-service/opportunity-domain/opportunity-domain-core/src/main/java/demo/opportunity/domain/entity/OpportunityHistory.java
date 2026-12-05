package demo.opportunity.domain.entity;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.UUID;

public record OpportunityHistory(OpportunityHistoryId id, ContributionId contributionId, OpportunityId opportunityId,
                                 ProductMarketId marketId, CatalogEntryId entryId, Opportunity.State previous,
                                 boolean active, Instant capturedAt) {
    public static OpportunityHistory capture(
            final Opportunity current, final ContributionId contributionId, final Instant capturedAt) {
        return new OpportunityHistory(new OpportunityHistoryId(UUID.randomUUID()), contributionId, current.id(),
                current.marketId(), current.entryId(), current.state(), current.isActive(), capturedAt);
    }
}
