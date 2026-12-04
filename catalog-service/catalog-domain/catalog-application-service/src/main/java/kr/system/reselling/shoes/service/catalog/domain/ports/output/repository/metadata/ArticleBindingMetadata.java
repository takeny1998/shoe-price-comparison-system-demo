package kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Builder
public record ArticleBindingMetadata(
        @NonNull UUID catalogBindingId,
        @Nullable String displayName,
        @Nullable String thumbnailUrl,
        @Nullable String detailUrl,
        @Nullable BigDecimal priceAmount,
        @Nullable String priceCurrency,
        @NonNull Instant observedAt
) {
}
