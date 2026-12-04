package kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonProperty;
import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record IntegrationEventPayload(
        @JsonProperty @Nullable UUID integrationId,
        @JsonProperty @Nullable UUID contributionId,
        @JsonProperty @Nullable ContributionStatus contributionStatus,
        @JsonProperty @Nullable Instant createdAt,
        @JsonProperty @Nullable List<String> failureMessages
) {}
