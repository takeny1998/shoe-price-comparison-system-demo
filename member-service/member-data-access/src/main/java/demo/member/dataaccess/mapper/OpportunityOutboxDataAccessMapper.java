package demo.member.dataaccess.mapper;

import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.dataaccess.entity.OpportunityOutboxEntity;

public final class OpportunityOutboxDataAccessMapper {
    public OpportunityOutboxEntity toEntity(final OpportunityOutboxMessage message) {
        return OpportunityOutboxEntity.builder()
                .type(message.type())
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .payload(message.payload())
                .build();
    }

    public OpportunityOutboxMessage toDomain(final OpportunityOutboxEntity entity) {
        return OpportunityOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .payload(entity.payload())
                .build();
    }
}
