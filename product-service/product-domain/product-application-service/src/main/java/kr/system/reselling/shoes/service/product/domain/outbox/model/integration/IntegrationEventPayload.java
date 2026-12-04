package kr.system.reselling.shoes.service.product.domain.outbox.model.integration;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record IntegrationEventPayload(
        @JsonProperty @NonNull UUID integrationId,
        @JsonProperty @JsonAlias("productId") @NonNull UUID observationId,
        @JsonProperty @NonNull IntegrationApprovalStatus integrationApprovalStatus,
        @JsonProperty @NonNull List<String> failureMessages,
        @JsonProperty @NonNull Instant createdAt)
{ }
