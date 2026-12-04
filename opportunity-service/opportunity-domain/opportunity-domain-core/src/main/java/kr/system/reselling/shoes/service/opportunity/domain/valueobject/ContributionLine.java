package kr.system.reselling.shoes.service.opportunity.domain.valueobject;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import lombok.Builder;

import java.time.Instant;

@Builder
public record ContributionLine(
        @NonNull ArticleVariant articleVariant,
        @Nullable Money sellingPrice,
        @Nullable Money buyingPrice,
        @Nullable Instant authorityAt,
        @Nullable Instant validUntil
) { }
