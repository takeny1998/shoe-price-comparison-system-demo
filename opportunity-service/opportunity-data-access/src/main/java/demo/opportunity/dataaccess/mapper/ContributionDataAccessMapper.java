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
import lombok.Builder;

public final class ContributionDataAccessMapper {
    public ContributionSnapshot toSnapshot(final Contribution contribution) {
        final List<OpportunityHistorySnapshot> histories = contribution.histories().stream()
                .map(history -> OpportunityHistorySnapshot.builder()
                        .id(history.id())
                        .contributionId(history.contributionId())
                        .opportunityId(history.opportunityId())
                        .marketId(history.marketId())
                        .entryId(history.entryId())
                        .previous(history.previous())
                        .capturedAt(history.capturedAt())
                        .build())
                .toList();
        return ContributionSnapshot.builder()
                .id(contribution.contributionId())
                .integrationId(contribution.integrationId())
                .productId(contribution.productId())
                .observationId(contribution.observationId())
                .revision(contribution.revision())
                .marketId(contribution.marketId())
                .authorityAt(contribution.authorityAt())
                .integratedAt(contribution.integratedAt())
                .validUntil(contribution.validUntil())
                .line(contribution.line())
                .histories(histories)
                .status(contribution.resolvedStatus())
                .releasedAt(contribution.releasedAt())
                .createdAt(contribution.createdAt())
                .build();
    }

    public Contribution toDomain(final ContributionSnapshot snapshot) {
        final List<OpportunityHistory> histories = snapshot.histories().stream()
                .map(history -> OpportunityHistory.builder()
                        .id(history.id())
                        .contributionId(history.contributionId())
                        .opportunityId(history.opportunityId())
                        .marketId(history.marketId())
                        .entryId(history.entryId())
                        .previous(history.previous())
                        .capturedAt(history.capturedAt())
                        .build())
                .toList();
        return Contribution.builder()
                .id(snapshot.id())
                .integrationId(snapshot.integrationId())
                .productId(snapshot.productId())
                .observationId(snapshot.observationId())
                .revision(snapshot.revision())
                .marketId(snapshot.marketId())
                .authorityAt(snapshot.authorityAt())
                .integratedAt(snapshot.integratedAt())
                .validUntil(snapshot.validUntil())
                .line(snapshot.line())
                .histories(histories)
                .status(snapshot.status())
                .releasedAt(snapshot.releasedAt())
                .createdAt(snapshot.createdAt())
                .build();
    }

    @Builder
    public record ContributionSnapshot(ContributionId id, IntegrationId integrationId, ProductId productId,
                                ObservationId observationId, long revision, ProductMarketId marketId, Instant authorityAt,
                                Instant integratedAt, Instant validUntil, ContributionLine line,
                                List<OpportunityHistorySnapshot> histories, ContributionStatus status,
                                Optional<Instant> releasedAt, Instant createdAt) {
        public ContributionSnapshot {
            histories = List.copyOf(histories);
        }
    }

    @Builder
    public record OpportunityHistorySnapshot(OpportunityHistoryId id, ContributionId contributionId, OpportunityId opportunityId,
                                      ProductMarketId marketId, CatalogEntryId entryId, Optional<Opportunity.State> previous,
                                      Instant capturedAt) {}
}
