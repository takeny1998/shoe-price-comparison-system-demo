package demo.opportunity.dataaccess.mapper;

import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.dataaccess.entity.IntegrationOutboxEntity;

public final class IntegrationOutboxDataAccessMapper {
    public IntegrationOutboxEntity toEntity(final IntegrationOutboxMessage message) {
        return IntegrationOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public IntegrationOutboxMessage toDomain(final IntegrationOutboxEntity entity) {
        return IntegrationOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .type(entity.type())
                .payload(entity.payload())
                .build();
    }
}
