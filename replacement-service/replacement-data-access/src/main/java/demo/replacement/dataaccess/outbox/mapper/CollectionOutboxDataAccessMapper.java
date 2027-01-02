package demo.replacement.dataaccess.outbox.mapper;

import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.dataaccess.outbox.entity.CollectionOutboxEntity;

import org.springframework.stereotype.Component;

@Component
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
        return CollectionOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .replacementId(entity.replacementId())
                .createdAt(entity.createdAt())
                .type(entity.type())
                .payload(entity.payload())
                .sagaStatus(entity.sagaStatus())
                .outboxStatus(entity.outboxStatus())
                .build();
    }
}
