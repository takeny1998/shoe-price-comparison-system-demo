package kr.system.reselling.shoes.service.opportunity.domain.entity;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ProfitId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

@Getter
@SuperBuilder
public class Profit extends BaseEntity<ProfitId> {

    private @Nullable ContributionId contributionId;

    private @NonNull ArticleVariant articleVariant;

    private @NonNull ProductMarketId sellingMarketId;

    private @NonNull ProductMarketId buyingMarketId;

    private @Nullable ObservationId sellingObservationId;

    private @Nullable ObservationId buyingObservationId;

    private @NonNull Money sellingPrice;

    private @NonNull Money buyingPrice;

    private @NonNull Money amount;

    private @NonNull Instant createdAt;

    public static @NonNull Profit create(
            final @NonNull Opportunity selling, final @NonNull Opportunity buying,
            final @NonNull Money sellingPrice, final @NonNull Money buyingPrice,
            final @NonNull Money amount, final @NonNull Instant createdAt) {
        return Profit.builder()
                .id(new ProfitId(UUID.randomUUID()))
                .articleVariant(selling.getArticleVariant())
                .sellingMarketId(selling.getMarketId())
                .buyingMarketId(buying.getMarketId())
                .sellingObservationId(selling.getObservationId())
                .buyingObservationId(buying.getObservationId())
                .sellingPrice(sellingPrice).buyingPrice(buyingPrice)
                .amount(amount).createdAt(createdAt).build();
    }
}
