package demo.opportunity.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.OpportunityHistoryId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class ContributionDataAccessMapper {
    public ContributionSnapshot toSnapshot(final Contribution contribution) {
        final List<OpportunityHistorySnapshot> histories = contribution.histories().stream()
                .map(history -> new OpportunityHistorySnapshot(history.id(), history.contributionId(),
                        history.opportunityId(), history.marketId(), history.entryId(), history.previous(),
                        history.capturedAt()))
                .toList();
        return new ContributionSnapshot(contribution.id(), contribution.integrationId(), contribution.productId(),
                contribution.observationId(), contribution.revision(), contribution.marketId(), contribution.authorityAt(),
                contribution.integratedAt(), contribution.validUntil(), contribution.line(), histories,
                contribution.status(), contribution.releasedAt(), contribution.createdAt());
    }

    public Contribution toDomain(final ContributionSnapshot snapshot) {
        final List<OpportunityHistory> histories = snapshot.histories().stream()
                .map(history -> new OpportunityHistory(history.id(), history.contributionId(), history.opportunityId(),
                        history.marketId(), history.entryId(), history.previous(), history.capturedAt()))
                .toList();
        return new Contribution(snapshot.id(), snapshot.integrationId(), snapshot.productId(),
                snapshot.observationId(), snapshot.revision(), snapshot.marketId(), snapshot.authorityAt(),
                snapshot.integratedAt(), snapshot.validUntil(), snapshot.line(), histories,
                snapshot.status(), snapshot.releasedAt(), snapshot.createdAt());
    }

    public record ContributionSnapshot(ContributionId id, IntegrationId integrationId, ProductId productId,
                                ObservationId observationId, long revision, ProductMarketId marketId, Instant authorityAt,
                                Instant integratedAt, Instant validUntil, ContributionLine line,
                                List<OpportunityHistorySnapshot> histories, ContributionStatus status,
                                Optional<Instant> releasedAt, Instant createdAt) {
        public ContributionSnapshot {
            histories = List.copyOf(histories);
        }
    }

    public record OpportunityHistorySnapshot(OpportunityHistoryId id, ContributionId contributionId, OpportunityId opportunityId,
                                      ProductMarketId marketId, CatalogEntryId entryId, Optional<Opportunity.State> previous,
                                      Instant capturedAt) {}
}
