package demo.market.dataaccess.mapper;

import demo.market.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.market.dataaccess.entity.ReplacementOutboxEntity;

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
