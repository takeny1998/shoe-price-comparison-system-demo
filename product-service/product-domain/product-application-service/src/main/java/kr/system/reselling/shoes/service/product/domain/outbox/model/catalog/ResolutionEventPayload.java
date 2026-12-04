package kr.system.reselling.shoes.service.product.domain.outbox.model.catalog;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;

import java.time.Instant;
import java.util.UUID;

public record ResolutionEventPayload(
        @NonNull UUID eventId,
        @NonNull UUID resolutionId,
        @NonNull String resolutionType,
        @NonNull String resolutionText,
        @Nullable BrandCode brandCode,
        @NonNull Instant createdAt) {
}
