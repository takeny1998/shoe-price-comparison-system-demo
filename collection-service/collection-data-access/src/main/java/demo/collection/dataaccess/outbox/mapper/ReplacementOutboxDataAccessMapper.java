package demo.collection.dataaccess.outbox.mapper;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.dataaccess.outbox.entity.ReplacementOutboxEntity;

import org.springframework.stereotype.Component;

@Component
public final class ReplacementOutboxDataAccessMapper {
    public ReplacementOutboxEntity toEntity(final ReplacementOutboxMessage message) {
        return new ReplacementOutboxEntity(message.messageId(), message.flowId(), message.sagaId(), message.createdAt(),
                message.type(), message.payload(), message.outboxStatus());
    }

    public ReplacementOutboxMessage toDomain(final ReplacementOutboxEntity entity) {
        return ReplacementOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .createdAt(entity.createdAt())
                .type(entity.type())
                .payload(entity.payload())
                .outboxStatus(entity.outboxStatus())
                .build();
    }
}
