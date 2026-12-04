package kr.system.reselling.shoes.service.opportunity.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
@SuperBuilder
public class Opportunity extends BaseEntity<OpportunityId> {

    private @NonNull ProductMarketId marketId;
    private @NonNull ArticleVariant articleVariant;
    private @Nullable ObservationId observationId;

    @Setter(AccessLevel.PRIVATE)
    private @Nullable Money maxSellingPrice;

    @Setter(AccessLevel.PRIVATE)
    private @Nullable Money minBuyingPrice;

    @Setter(AccessLevel.PRIVATE)
    private @Nullable Instant authorityAt;

    @Setter(AccessLevel.PRIVATE)
    private @Nullable Instant integratedAt;

    @Setter(AccessLevel.PRIVATE)
    private @Nullable Instant validUntil;

    @Setter(AccessLevel.PRIVATE)
    private @Nullable Instant invalidatedAt;

    public static @NonNull Opportunity create(final @NonNull ProductMarketId marketId,
            final @NonNull ArticleVariant articleVariant) {
        return Opportunity.builder().id(new OpportunityId(UUID.randomUUID()))
                .marketId(marketId).articleVariant(articleVariant).build();
    }

    public boolean isInitialized() {
        return observationId != null;
    }

    public boolean isActive() {
        return isInitialized() && invalidatedAt == null;
    }

    public boolean notCompatible(final @NonNull ProductMarketId marketId,
                                 final @Nullable ContributionLine contributionLine) {
        return contributionLine == null
                || !Objects.equals(this.marketId, marketId)
                || !Objects.equals(articleVariant, contributionLine.articleVariant());
    }

    public boolean matches(final @NonNull ObservationId observationId, final @NonNull ContributionLine line) {
        return isActive()
                && Objects.equals(this.observationId, observationId)
                && Objects.equals(maxSellingPrice, line.sellingPrice())
                && Objects.equals(minBuyingPrice, line.buyingPrice())
                && Objects.equals(validUntil, line.validUntil());
    }

    public void apply(final @NonNull ObservationId observationId,
                      final @NonNull Instant integratedAt,
                      final @NonNull ContributionLine line) {
        this.observationId = observationId;
        setMaxSellingPrice(line.sellingPrice());
        setMinBuyingPrice(line.buyingPrice());
        setAuthorityAt(line.authorityAt());
        setIntegratedAt(integratedAt);
        setValidUntil(line.validUntil());
        setInvalidatedAt(null);
    }

    public void deactivate(final @NonNull ObservationId observationId,
                           final @NonNull Instant authorityAt,
                           final @NonNull Instant integratedAt,
                           final @NonNull Instant validUntil,
                           final @NonNull Instant invalidatedAt) {
        this.observationId = observationId;
        setAuthorityAt(authorityAt);
        setIntegratedAt(integratedAt);
        setValidUntil(validUntil);
        setInvalidatedAt(invalidatedAt);
    }

    public void restore(final @NonNull OpportunityHistory history,
                        final @NonNull Instant compensatedAt) {
        if (history.getObservationId() != null) {
            this.observationId = history.getObservationId();
            setMaxSellingPrice(history.getMaxSellingPrice());
            setMinBuyingPrice(history.getMinBuyingPrice());
            setAuthorityAt(history.getAuthorityAt());
            setIntegratedAt(history.getIntegratedAt());
            setValidUntil(history.getValidUntil());
        }
        final @Nullable Instant historyCreatedAt = history.getCreatedAt();
        setInvalidatedAt(history.isActive()
                ? null
                : (historyCreatedAt != null ? historyCreatedAt : compensatedAt));
    }

}
