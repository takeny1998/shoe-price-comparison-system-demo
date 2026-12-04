package kr.system.reselling.shoes.service.member.domain.outbox.model.delivery;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DiscordDeliveryPayload(
        @JsonProperty @NonNull UUID notificationId,
        @JsonProperty @Nullable UUID profitCalculationId,
        @JsonProperty @NonNull BigDecimal profit,
        @JsonProperty @NonNull Instant createdAt,
        @JsonProperty @NonNull DiscordRecipientPayload recipient) {

    public record DiscordRecipientPayload(
            @JsonProperty @NonNull String discordUserId,
            @JsonProperty @NonNull String dmChannelId) {
    }
}
