package kr.system.reselling.shoes.service.opportunity.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityHistoryId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

@Getter
@SuperBuilder
public class OpportunityHistory extends BaseEntity<OpportunityHistoryId> {

    private @Nullable ContributionId contributionId;

    private @NonNull OpportunityId opportunityId;
    private @Nullable ObservationId observationId;
    private @NonNull ProductMarketId marketId;
    private @NonNull ArticleVariant articleVariant;

    private boolean active;

    private @Nullable Money maxSellingPrice;
    private @Nullable Money minBuyingPrice;

    private @Nullable Instant authorityAt;
    private @Nullable Instant integratedAt;
    private @Nullable Instant validUntil;
    private @Nullable Instant createdAt;

    public static @NonNull OpportunityHistory capture(final @NonNull Opportunity current,
            final @NonNull ContributionId contributionId, final @NonNull Instant createdAt) {
        final OpportunityHistory history = OpportunityHistory.builder()
                .opportunityId(current.getId())
                .observationId(current.getObservationId())
                .marketId(current.getMarketId())
                .articleVariant(current.getArticleVariant())
                .active(current.isActive())
                .maxSellingPrice(current.getMaxSellingPrice())
                .minBuyingPrice(current.getMinBuyingPrice())
                .authorityAt(current.getAuthorityAt())
                .integratedAt(current.getIntegratedAt())
                .validUntil(current.getValidUntil())
                .createdAt(current.isActive() ? createdAt : current.getInvalidatedAt())
                .build();
        history.initialize(contributionId);
        return history;
    }

    public void initialize(final @NonNull ContributionId contributionId) {
        setId(new OpportunityHistoryId(UUID.randomUUID()));
        this.contributionId = contributionId;
    }
}
