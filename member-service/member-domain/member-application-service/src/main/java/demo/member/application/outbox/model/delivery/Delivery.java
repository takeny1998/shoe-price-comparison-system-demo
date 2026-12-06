package demo.member.application.outbox.model.delivery;

import java.util.UUID;

public record Delivery(UUID messageId, DiscordDeliveryPayload payload) {}
