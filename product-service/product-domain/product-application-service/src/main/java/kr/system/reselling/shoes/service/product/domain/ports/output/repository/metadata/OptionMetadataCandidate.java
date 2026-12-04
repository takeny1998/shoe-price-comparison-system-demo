package kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.util.UUID;

public record OptionMetadataCandidate(
        @NonNull UUID observationOptionId,
        @Nullable String detailUrl,
        @Nullable BigDecimal calculatedPrice,
        @Nullable Boolean inStock,
        @Nullable String sizeText) {
}
