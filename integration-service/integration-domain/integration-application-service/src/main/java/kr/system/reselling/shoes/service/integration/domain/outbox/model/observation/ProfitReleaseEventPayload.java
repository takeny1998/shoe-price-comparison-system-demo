package kr.system.reselling.shoes.service.integration.domain.outbox.model.observation;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record ProfitReleaseEventPayload(
        @JsonProperty @NonNull UUID integrationId,
        @JsonProperty @NonNull Instant createdAt
) { }
