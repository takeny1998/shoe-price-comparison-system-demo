package demo.replacement.dataaccess.mapper;

import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.dataaccess.entity.MarketOutboxEntity;

public final class MarketOutboxDataAccessMapper {
    public MarketOutboxEntity toEntity(final MarketOutboxMessage message) {
        return MarketOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .replacementId(message.replacementId())
                .createdAt(message.createdAt())
                .type(message.type())
                .payload(message.payload())
                .updateId(message.updateId())
                .sagaStatus(message.sagaStatus())
                .outboxStatus(message.outboxStatus())
                .build();
    }

    public MarketOutboxMessage toDomain(final MarketOutboxEntity entity) {
        return new MarketOutboxMessage(entity.messageId(), entity.flowId(), entity.sagaId(), entity.replacementId(),
                entity.createdAt(), entity.type(), entity.payload(), entity.updateId(), entity.sagaStatus(), entity.outboxStatus());
    }
}
