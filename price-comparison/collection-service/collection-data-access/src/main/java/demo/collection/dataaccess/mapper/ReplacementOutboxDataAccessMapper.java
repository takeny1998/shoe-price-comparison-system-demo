package demo.collection.dataaccess.mapper;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.dataaccess.entity.ReplacementOutboxEntity;

public final class ReplacementOutboxDataAccessMapper {
    public ReplacementOutboxEntity toEntity(final ReplacementOutboxMessage message) {
        return new ReplacementOutboxEntity(message.messageId(), message.flowId(), message.sagaId(), message.createdAt(),
                message.type(), message.payload(), message.outboxStatus());
    }

    public ReplacementOutboxMessage toDomain(final ReplacementOutboxEntity entity) {
        return new ReplacementOutboxMessage(entity.messageId(), entity.flowId(), entity.sagaId(), entity.createdAt(),
                entity.type(), entity.payload(), entity.outboxStatus());
    }
}
