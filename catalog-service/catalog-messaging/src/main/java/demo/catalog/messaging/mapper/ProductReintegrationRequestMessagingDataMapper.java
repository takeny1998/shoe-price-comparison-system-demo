package demo.catalog.messaging.mapper;

import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import demo.common.messaging.ProductMessages.CatalogInterpretation;

public final class ProductReintegrationRequestMessagingDataMapper {
    public CatalogInterpretation toCatalogInterpretation(final InterpretationRequest message) {
        return new CatalogInterpretation(message.productId().value(),
                message.observationId().value(), message.target().value(), message.changedAt());
    }
}
