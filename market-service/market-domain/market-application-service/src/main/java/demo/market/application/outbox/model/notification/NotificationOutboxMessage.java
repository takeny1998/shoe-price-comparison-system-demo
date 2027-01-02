package demo.market.application.outbox.model.notification;

import demo.outbox.OutboxStatus;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record NotificationOutboxMessage(
        UUID messageId, UUID flowId, Instant createdAt, String payload, OutboxStatus outboxStatus) {}
