package demo.member.messaging.message;

import java.math.BigDecimal;
import java.util.UUID;
import lombok.Builder;

@Builder
public record DiscordDeliveryMessage(UUID messageId, UUID memberId, UUID notificationId, BigDecimal profit) {}
