package demo.catalog.messaging.mapper;

import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import demo.common.messaging.ProductMessages.CatalogInterpretation;

public final class ProductReintegrationRequestMessagingDataMapper {
    public CatalogInterpretation toCatalogInterpretation(final ProductOutboxMessage message) {
        return CatalogInterpretation.builder()
                .productId(message.payload().productId().value())
                .observationId(message.payload().observationId().value())
                .catalogEntryId(message.payload().target().value())
                .changedAt(message.payload().changedAt())
                .build();
    }
}
