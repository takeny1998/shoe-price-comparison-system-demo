package demo.opportunity.dataaccess.entity;

import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import java.util.UUID;
import lombok.Builder;

@Builder
public record NotificationOutboxEntity(
        UUID messageId,
        UUID flowId,
        UUID sagaId,
        String type,
        NotificationEventPayload payload) {}
