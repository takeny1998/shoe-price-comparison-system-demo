package demo.replacement.dataaccess.mapper;

import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.dataaccess.entity.CollectionOutboxEntity;

public final class CollectionOutboxDataAccessMapper {
    public CollectionOutboxEntity toEntity(final CollectionOutboxMessage message) {
        return CollectionOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .replacementId(message.replacementId())
                .createdAt(message.createdAt())
                .type(message.type())
                .payload(message.payload())
                .sagaStatus(message.sagaStatus())
                .outboxStatus(message.outboxStatus())
                .build();
    }

    public CollectionOutboxMessage toDomain(final CollectionOutboxEntity entity) {
        return new CollectionOutboxMessage(entity.messageId(), entity.flowId(), entity.sagaId(), entity.replacementId(),
                entity.createdAt(), entity.type(), entity.payload(), entity.sagaStatus(), entity.outboxStatus());
    }
}
