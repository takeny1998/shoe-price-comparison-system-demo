package demo.member.dataaccess.entity;

import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import java.util.UUID;
import lombok.Builder;

@Builder
public record DeliveryOutboxEntity(
        String type,
        UUID messageId,
        DiscordDeliveryPayload payload) {}
