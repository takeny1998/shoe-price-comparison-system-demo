package kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record IntegrationContributionEventPayload(
        @JsonProperty @NonNull UUID integrationId,
        @JsonProperty @JsonAlias("productId") @NonNull UUID observationId,
        @JsonProperty long revision,
        @JsonProperty @NonNull String marketCode,
        @JsonProperty @NonNull String marketProductCode,
        @JsonProperty @NonNull Instant observedAt,
        @JsonProperty @NonNull Instant integratedAt,
        @JsonProperty @NonNull Instant validUntil,
        @JsonProperty @NonNull String integrationStatus,
        @JsonProperty @NonNull List<IntegrationContributionEventLine> lines,
        @JsonProperty @NonNull Instant createdAt
) { }
