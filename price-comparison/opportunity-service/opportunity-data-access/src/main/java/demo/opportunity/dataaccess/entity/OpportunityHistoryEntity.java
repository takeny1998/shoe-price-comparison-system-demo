package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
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
        String marketCode,
        ItemId entryId,
        Optional<OpportunityStateEmbeddable> previous,
        Instant capturedAt) {}
