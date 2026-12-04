package kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public record ObservationOptionMetadata(@NonNull UUID observationOptionId, @Nullable String detailUrl) {
}
