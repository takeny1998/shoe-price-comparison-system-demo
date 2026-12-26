package demo.collection.dataaccess.mapper;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.dataaccess.entity.ReplacementOutboxEntity;

public final class ReplacementOutboxDataAccessMapper {
    public ReplacementOutboxEntity toEntity(final ReplacementOutboxMessage<?> message) {
        return ReplacementOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .createdAt(message.createdAt())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public ReplacementOutboxMessage<?> toDomain(final ReplacementOutboxEntity entity) {
        return ReplacementOutboxMessage.<ReplacementOutboxMessage.Payload>builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .createdAt(entity.createdAt())
                .type(entity.type())
                .payload(entity.payload())
                .build();
    }
}
