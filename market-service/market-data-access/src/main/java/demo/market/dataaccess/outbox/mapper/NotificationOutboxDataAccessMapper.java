package demo.market.dataaccess.outbox.mapper;

import demo.market.application.outbox.model.notification.NotificationOutboxMessage;
import demo.market.dataaccess.outbox.entity.NotificationOutboxEntity;

import org.springframework.stereotype.Component;

@Component
public final class NotificationOutboxDataAccessMapper {
    public NotificationOutboxEntity toEntity(final NotificationOutboxMessage message) {
        return new NotificationOutboxEntity(message.messageId(), message.flowId(), message.createdAt(),
                message.payload(), message.outboxStatus());
    }

    public NotificationOutboxMessage toDomain(final NotificationOutboxEntity entity) {
        return NotificationOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .createdAt(entity.createdAt())
                .payload(entity.payload())
                .outboxStatus(entity.outboxStatus())
                .build();
    }
}
