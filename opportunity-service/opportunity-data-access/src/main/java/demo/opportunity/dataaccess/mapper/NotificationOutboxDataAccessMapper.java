package demo.opportunity.dataaccess.mapper;

import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import java.util.UUID;
import lombok.Builder;

public final class NotificationOutboxDataAccessMapper {
    public Snapshot toSnapshot(final NotificationOutboxMessage message) {
        return Snapshot.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public NotificationOutboxMessage toDomain(final Snapshot snapshot) {
        return NotificationOutboxMessage.builder()
                .messageId(snapshot.messageId())
                .flowId(snapshot.flowId())
                .sagaId(snapshot.sagaId())
                .type(snapshot.type())
                .payload(snapshot.payload())
                .build();
    }

    @Builder
    public record Snapshot(UUID messageId, UUID flowId, UUID sagaId, String type, NotificationEventPayload payload) {}
}
