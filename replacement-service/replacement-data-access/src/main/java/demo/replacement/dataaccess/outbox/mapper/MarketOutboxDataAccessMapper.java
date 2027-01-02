package demo.replacement.dataaccess.outbox.mapper;

import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.dataaccess.outbox.entity.MarketOutboxEntity;

import org.springframework.stereotype.Component;

@Component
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
        return MarketOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .replacementId(entity.replacementId())
                .createdAt(entity.createdAt())
                .type(entity.type())
                .payload(entity.payload())
                .updateId(entity.updateId())
                .sagaStatus(entity.sagaStatus())
                .outboxStatus(entity.outboxStatus())
                .build();
    }
}
