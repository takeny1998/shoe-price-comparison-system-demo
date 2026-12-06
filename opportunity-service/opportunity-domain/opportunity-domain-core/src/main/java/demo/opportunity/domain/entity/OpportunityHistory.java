package demo.opportunity.domain.entity;

import java.util.Optional;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.UUID;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class OpportunityHistory {
    @EqualsAndHashCode.Include
    private final OpportunityHistoryId id;
    private final ContributionId contributionId;
    private final OpportunityId opportunityId;
    private final ProductMarketId marketId;
    private final CatalogEntryId entryId;
    private final Optional<Opportunity.State> previous;
    private final Instant capturedAt;

    public Optional<Opportunity.State> activePrevious() {
        return previous.filter(Opportunity.State::isActive);
    }

    public static OpportunityHistory capture(
            final Opportunity current, final ContributionId contributionId, final Instant capturedAt) {
        return new OpportunityHistory(new OpportunityHistoryId(UUID.randomUUID()), contributionId, current.id(),
                current.marketId(), current.entryId(), current.state(), capturedAt);
    }
}
