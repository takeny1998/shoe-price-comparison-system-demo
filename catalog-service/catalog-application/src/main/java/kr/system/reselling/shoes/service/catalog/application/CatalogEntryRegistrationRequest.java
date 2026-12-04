package kr.system.reselling.shoes.service.catalog.application;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CatalogEntryRegistrationRequest(
        @Nullable CatalogCollectionMetadata _metadata,
        @NotEmpty @NonNull List<@NotNull CatalogEntryRegistrationItem> entries) {

    public record CatalogCollectionMetadata(
            @Nullable Instant timestamp,
            @Nullable List<String> urls,
            @Nullable CatalogBindingBasis basis) {
    }

    public record CatalogBindingBasis(@Nullable String binding) {
    }

    public record CatalogEntryRegistrationItem(
            CatalogApplicationService.@NonNull RegisterCommand request,
            @Nullable CatalogEntryMetadata _metadata) {
    }

    public record CatalogEntryMetadata(
            @Nullable Map<String, ArticleObservationMetadata> bindings) {
    }

    public record ArticleObservationMetadata(
            @Nullable String displayName,
            @Nullable String thumbnailUrl,
            @Nullable String detailUrl,
            @Nullable ObservedPrice price) {
    }

    public record ObservedPrice(
            @Nullable BigDecimal amount,
            @Nullable String currency) {
    }
}
