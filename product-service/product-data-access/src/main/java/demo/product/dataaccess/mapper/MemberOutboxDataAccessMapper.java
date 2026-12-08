package demo.product.dataaccess.mapper;

import demo.product.application.outbox.model.member.MemberOutboxMessage;
import demo.product.dataaccess.entity.MemberOutboxEntity;

public final class MemberOutboxDataAccessMapper {
    public MemberOutboxEntity toEntity(final MemberOutboxMessage message) {
        return MemberOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public MemberOutboxMessage toDomain(final MemberOutboxEntity entity) {
        return MemberOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .sagaId(entity.sagaId())
                .type(entity.type())
                .payload(entity.payload())
                .build();
    }
}
