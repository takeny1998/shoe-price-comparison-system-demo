package kr.system.reselling.shoes.service.product.domain.outbox.model.collection;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record CollectionEventPayload (
        @NotNull
        @JsonProperty
        @JsonAlias("productId")
        @NonNull UUID observationId,

        @NotNull
        @JsonProperty
        @NonNull Instant observedAt,

        @NotNull
        @JsonProperty
        @NonNull Instant createdAt
) { }
