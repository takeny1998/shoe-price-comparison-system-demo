package demo.catalog.messaging.mapper;

import demo.catalog.application.outbox.model.product.InterpretationRequest;
import demo.common.messaging.ProductMessages.CatalogInterpretation;

public final class ProductReintegrationRequestMessagingDataMapper {
    public CatalogInterpretation toCatalogInterpretation(final InterpretationRequest message) {
        return new CatalogInterpretation(message.payload().productId().value(),
                message.payload().observationId().value(), message.payload().target().value(), message.payload().changedAt());
    }
}
