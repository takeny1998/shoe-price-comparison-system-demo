package demo.member.dataaccess.mapper;

import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.dataaccess.entity.ProductOutboxEntity;

public final class ProductOutboxDataAccessMapper {
    public ProductOutboxEntity toEntity(final ProductOutboxMessage message) {
        return ProductOutboxEntity.builder()
                .type(message.type())
                .messageId(message.messageId())
                .sagaId(message.sagaId())
                .payload(message.payload())
                .sagaStatus(message.sagaStatus())
                .build();
    }

    public ProductOutboxMessage toDomain(final ProductOutboxEntity entity) {
        return ProductOutboxMessage.builder()
                .messageId(entity.messageId())
                .sagaId(entity.sagaId())
                .payload(entity.payload())
                .sagaStatus(entity.sagaStatus())
                .build();
    }
}
