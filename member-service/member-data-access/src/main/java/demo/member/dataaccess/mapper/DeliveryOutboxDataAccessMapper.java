package demo.member.dataaccess.mapper;

import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.dataaccess.entity.DeliveryOutboxEntity;

public final class DeliveryOutboxDataAccessMapper {
    public DeliveryOutboxEntity toEntity(final DeliveryOutboxMessage message) {
        return DeliveryOutboxEntity.builder()
                .type(message.type())
                .messageId(message.messageId())
                .payload(message.payload())
                .build();
    }

    public DeliveryOutboxMessage toDomain(final DeliveryOutboxEntity entity) {
        return DeliveryOutboxMessage.builder()
                .messageId(entity.messageId())
                .payload(entity.payload())
                .build();
    }
}
