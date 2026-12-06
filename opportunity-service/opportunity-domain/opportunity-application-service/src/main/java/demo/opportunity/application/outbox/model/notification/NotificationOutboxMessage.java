package demo.opportunity.application.outbox.model.notification;

import java.util.UUID;

public record NotificationOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, NotificationEventPayload payload) {}
