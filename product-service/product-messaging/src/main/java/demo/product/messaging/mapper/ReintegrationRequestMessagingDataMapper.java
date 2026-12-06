package demo.product.messaging.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.common.messaging.ProductMessages.CatalogInterpretation;
import demo.product.application.ports.input.message.listener.ProductMessageListener;

public final class ReintegrationRequestMessagingDataMapper {
    public ProductMessageListener.ReintegrationRequest toReintegrationRequest(final MessageEnvelope<ProductMessages.CatalogInterpretation> message) {
        final CatalogInterpretation payload = message.payload();
        return new ProductMessageListener.ReintegrationRequest(
                message.messageId(), message.flowId(), new ProductId(payload.productId()),
                new ObservationId(payload.observationId()), new CatalogEntryId(payload.catalogEntryId()),
                payload.changedAt());
    }
}
