package demo.product.dataaccess.mapper;

import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.dataaccess.entity.IntegrationOutboxEntity;

public final class IntegrationOutboxDataAccessMapper {
    public IntegrationOutboxEntity toEntity(final IntegrationOutboxMessage<?> message) {
        return IntegrationOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public IntegrationOutboxMessage<?> toDomain(final IntegrationOutboxEntity entity) {
        return IntegrationOutboxMessage.<IntegrationOutboxMessage.Payload>builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .type(entity.type())
                .payload(entity.payload())
                .build();
    }
}
