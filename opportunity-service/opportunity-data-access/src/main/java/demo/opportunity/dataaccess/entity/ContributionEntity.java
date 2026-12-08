package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ContributionId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.Builder;

@Builder
public record ContributionEntity(
        ContributionId id,
        IntegrationId integrationId,
        ProductId productId,
        ObservationId observationId,
        long revision,
        ProductMarketId marketId,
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
