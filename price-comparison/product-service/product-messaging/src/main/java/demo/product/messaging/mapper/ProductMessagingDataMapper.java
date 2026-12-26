package demo.product.messaging.mapper;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.IntegrationRequest;
import demo.product.application.ports.input.message.listener.ProductMessageListener;
import java.util.UUID;

public final class ProductMessagingDataMapper {
    public ProductMessages.IntegrationCreation toIntegrationCreation(final IntegrationRequest payload) {
        return ProductMessages.IntegrationCreation.builder()
                .productId(payload.productId().value())
                .observationId(payload.observationId().value())
                .revision(payload.revision())
                .catalogEntryId(payload.catalogEntryId().value())
                .marketCode(payload.market().marketCode())
                .marketProductCode(payload.market().marketProductCode())
                .tradeType(payload.tradeType().name())
                .price(payload.price().amount())
                .observedAt(payload.observedAt())
                .integratedAt(payload.integratedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public ProductMessages.ApprovalResponse toApprovalResponse(final ApprovalResponse payload) {
        return ProductMessages.ApprovalResponse.builder()
                .integrationId(payload.integrationId().value())
                .status(payload.status().name())
                .cancellation(payload.cancellation())
                .failures(payload.failures())
                .build();
    }

    public ProductMessageListener.ApprovalRequest toApprovalRequest(final MessageEnvelope<ProductMessages.ApprovalRequest> message, final UUID sagaId) {
        final demo.common.messaging.ProductMessages.ApprovalRequest payload = message.payload();
        return ProductMessageListener.ApprovalRequest.builder()
                .flowId(message.flowId())
                .sagaId(sagaId)
                .integrationId(new IntegrationId(payload.integrationId()))
                .observationId(new ObservationId(payload.observationId()))
                .revision(payload.revision())
                .build();
    }

}
