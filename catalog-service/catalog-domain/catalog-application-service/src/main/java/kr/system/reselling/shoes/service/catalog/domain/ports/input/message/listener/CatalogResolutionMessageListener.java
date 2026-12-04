package kr.system.reselling.shoes.service.catalog.domain.ports.input.message.listener;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;

import java.time.Instant;
import java.util.UUID;

public interface CatalogResolutionMessageListener {

    void onResolutionCreated(@Valid @NonNull ResolutionCreatedRequest request);

    record ResolutionCreatedRequest(
            @NotNull @NonNull UUID eventId,
            @NotNull @NonNull UUID resolutionId,
            @NotNull @NonNull String resolutionType,
            @NotNull @NonNull BindingText resolutionText,
            @Nullable BrandCode brandCode,
            @NotNull @NonNull Instant createdAt) {
    }
}
