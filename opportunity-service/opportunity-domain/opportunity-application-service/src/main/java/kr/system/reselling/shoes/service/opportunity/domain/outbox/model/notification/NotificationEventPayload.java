package kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification;

import org.jspecify.annotations.NonNull;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record NotificationEventPayload(
        @JsonProperty @NonNull UUID articleId,
        @JsonProperty @NonNull UUID sizeId,
        @JsonProperty @NonNull NotificationEventProfit profit,
        @JsonProperty @NonNull Instant createdAt
) { }
