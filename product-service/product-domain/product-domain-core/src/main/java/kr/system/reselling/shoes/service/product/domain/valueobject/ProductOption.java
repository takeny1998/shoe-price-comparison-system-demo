package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;

import java.util.List;
import java.util.Set;

public record ProductOption(
        @NonNull ObservationOptionId observationOptionId,
        @NonNull Set<ArticleVariant> articleVariants,
        @NonNull Money basePrice,
        @NonNull List<PromotionId> promotionIds) {

    public ProductOption {
        articleVariants = Set.copyOf(articleVariants);
        promotionIds = List.copyOf(promotionIds);
    }
}
