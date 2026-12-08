package demo.opportunity.dataaccess.mapper;

import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.dataaccess.entity.NotificationOutboxEntity;

public final class NotificationOutboxDataAccessMapper {
    public NotificationOutboxEntity toEntity(final NotificationOutboxMessage message) {
        return NotificationOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public NotificationOutboxMessage toDomain(final NotificationOutboxEntity entity) {
        return NotificationOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .type(entity.type())
                .payload(entity.payload())
                .build();
    }
}
