package demo.opportunity.dataaccess.mapper;

import demo.opportunity.dataaccess.entity.ContributionEntity;
import demo.opportunity.dataaccess.entity.ContributionLineEmbeddable;
import demo.opportunity.dataaccess.entity.OpportunityHistoryEntity;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.valueobject.ContributionLine;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionDataAccessMapper {
    private final OpportunityDataAccessMapper opportunityMapper;

    public ContributionEntity toEntity(final Contribution contribution) {
        final ContributionLine line = contribution.line();
        final List<OpportunityHistoryEntity> histories = contribution.histories().stream()
                .map(history -> OpportunityHistoryEntity.builder()
                        .id(history.id())
                        .contributionId(history.contributionId())
                        .opportunityId(history.opportunityId())
                        .marketCode(history.marketCode())
                        .entryId(history.entryId())
                        .previous(history.previous().map(opportunityMapper::toEmbeddable))
                        .capturedAt(history.capturedAt())
                        .build())
                .toList();
        return ContributionEntity.builder()
                .id(contribution.contributionId())
                .integrationId(contribution.integrationId())
                .productId(contribution.productId())
                .observationId(contribution.observationId())
                .revision(contribution.revision())
                .marketCode(contribution.marketCode())
                .authorityAt(contribution.authorityAt())
                .integratedAt(contribution.integratedAt())
                .validUntil(contribution.validUntil())
                .line(ContributionLineEmbeddable.builder()
                        .productId(line.productId())
                        .catalogEntryId(line.catalogEntryId())
                        .sellingPrice(line.sellingPrice())
                        .buyingPrice(line.buyingPrice())
                        .authorityAt(line.authorityAt())
                        .validUntil(line.validUntil())
                        .build())
                .histories(histories)
                .status(contribution.resolvedStatus())
                .releasedAt(contribution.releasedAt())
                .createdAt(contribution.createdAt())
                .build();
    }

    public Contribution toDomain(final ContributionEntity entity) {
        final List<OpportunityHistory> histories = entity.histories().stream()
                .map(history -> OpportunityHistory.builder()
                        .id(history.id())
                        .contributionId(history.contributionId())
                        .opportunityId(history.opportunityId())
                        .marketCode(history.marketCode())
                        .entryId(history.entryId())
                        .previous(history.previous().map(opportunityMapper::toDomainState))
                        .capturedAt(history.capturedAt())
                        .build())
                .toList();
        final ContributionLineEmbeddable line = entity.line();
        return Contribution.builder()
                .id(entity.id())
                .integrationId(entity.integrationId())
                .productId(entity.productId())
                .observationId(entity.observationId())
                .revision(entity.revision())
                .marketCode(entity.marketCode())
                .authorityAt(entity.authorityAt())
                .integratedAt(entity.integratedAt())
                .validUntil(entity.validUntil())
                .line(ContributionLine.builder()
                        .productId(line.productId())
                        .catalogEntryId(line.catalogEntryId())
                        .sellingPrice(line.sellingPrice())
                        .buyingPrice(line.buyingPrice())
                        .authorityAt(line.authorityAt())
                        .validUntil(line.validUntil())
                        .build())
                .histories(histories)
                .status(entity.status())
                .releasedAt(entity.releasedAt())
                .createdAt(entity.createdAt())
                .build();
    }
}
