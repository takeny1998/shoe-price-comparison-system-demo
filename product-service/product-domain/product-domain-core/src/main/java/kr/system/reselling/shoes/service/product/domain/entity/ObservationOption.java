package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.Set;
import java.util.UUID;

@Getter
@SuperBuilder
public class ObservationOption extends BaseEntity<ObservationOptionId> {

    private @Nullable ResolutionId articleResolutionId;
    private @Nullable ResolutionId sizeResolutionId;
    @Builder.Default
    private @NonNull Set<ArticleVariant> articleVariants = Set.of();
    private @Nullable Money calculatedPrice;
    private @Nullable Boolean inStock;

    public void initialize(final @NonNull Resolution article, final @NonNull Resolution size) {
        final Set<ArticleVariant> variants = article.resolveArticleVariants(size);
        setId(new ObservationOptionId(UUID.randomUUID()));
        articleResolutionId = article.getId();
        sizeResolutionId = size.getId();
        articleVariants = variants;
    }

    public void calculatePrice(final @Nullable Money price) {
        calculatedPrice = price;
    }

    public boolean updateArticleVariants(final @NonNull Set<ArticleVariant> nextVariants) {
        final Set<ArticleVariant> next = Set.copyOf(nextVariants);
        if (articleVariants.equals(next)) {
            return false;
        }
        articleVariants = next;
        return true;
    }
}
