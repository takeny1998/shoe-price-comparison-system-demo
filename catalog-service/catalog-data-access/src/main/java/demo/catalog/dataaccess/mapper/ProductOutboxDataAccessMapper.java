package demo.catalog.dataaccess.mapper;

import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import demo.catalog.dataaccess.entity.ProductOutboxEntity;

public final class ProductOutboxDataAccessMapper {
    public ProductOutboxEntity toEntity(final ProductOutboxMessage message) {
        return ProductOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public ProductOutboxMessage toDomain(final ProductOutboxEntity entity) {
        return ProductOutboxMessage.builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .type(entity.type())
                .payload(entity.payload())
                .build();
    }
}
