package demo.opportunity.dataaccess.mapper;

import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import java.util.UUID;

public final class NotificationOutboxDataAccessMapper {
    public Snapshot toSnapshot(final NotificationOutboxMessage message) {
        return new Snapshot(message.messageId(), message.flowId(), message.sagaId(), message.type(), message.payload());
    }

    public NotificationOutboxMessage toDomain(final Snapshot snapshot) {
        return new NotificationOutboxMessage(snapshot.messageId(), snapshot.flowId(), snapshot.sagaId(), snapshot.type(), snapshot.payload());
    }

    public record Snapshot(UUID messageId, UUID flowId, UUID sagaId, String type, NotificationEventPayload payload) {}
}
