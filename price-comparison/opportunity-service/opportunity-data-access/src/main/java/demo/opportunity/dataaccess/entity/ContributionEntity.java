package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.opportunity.domain.valueobject.ContributionId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.Builder;

@Builder
public record ContributionEntity(
        ContributionId id,
        ReplacementId integrationId,
        ProductId productId,
        CollectionId observationId,
        long revision,
        String marketCode,
        Instant authorityAt,
        Instant integratedAt,
        Instant validUntil,
        ContributionLineEmbeddable line,
        List<OpportunityHistoryEntity> histories,
        ContributionStatus status,
        Optional<Instant> releasedAt,
        Instant createdAt) {
    public ContributionEntity {
        histories = List.copyOf(histories);
    }
}
