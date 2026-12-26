package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.Optional;
import lombok.Builder;

@Builder
public record OpportunityHistoryEntity(
        OpportunityHistoryId id,
        ContributionId contributionId,
        OpportunityId opportunityId,
        ProductMarketId marketId,
        CatalogEntryId entryId,
        Optional<OpportunityStateEmbeddable> previous,
        Instant capturedAt) {}
