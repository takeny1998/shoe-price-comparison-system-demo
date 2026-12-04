package kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import lombok.Builder;

import java.util.UUID;

@Builder
public record ProductMetadata(
        @NonNull UUID productId,
        @Nullable String displayName,
        @Nullable String thumbnailUrl,
        @Nullable String detailUrl
) {
}
