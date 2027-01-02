package demo.collection.messaging.mapper;

import demo.collection.application.outbox.model.replacement.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ProductReplacementEventPayload;
import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageEnvelope;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class CollectionMessagingDataMapper {
    public CollectionMessages.ReplacementRequest toReplacementRequest(final ProductReplacementEventPayload payload) {
        return CollectionMessages.ReplacementRequest.builder()
                .productId(payload.productId())
                .collectionId(payload.collectionId())
                .itemId(payload.itemId())
                .marketCode(payload.marketCode())
                .tradeType(payload.tradeType().name())
                .price(payload.price())
                .revision(payload.revision())
                .collectedAt(payload.collectedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public CollectionMessages.ApprovalResponse toApprovalResponse(final ApprovalResponse payload) {
        return CollectionMessages.ApprovalResponse.builder()
                .replacementId(payload.replacementId())
                .status(payload.status().name())
                .cancellation(payload.cancellation())
                .failures(payload.failures())
                .build();
    }

    public CollectionMessageListener.ApprovalRequest toApprovalRequest(
            final MessageEnvelope<CollectionMessages.ApprovalRequest> message, final UUID sagaId) {
        final CollectionMessages.ApprovalRequest payload = message.payload();
        return CollectionMessageListener.ApprovalRequest.builder()
                .flowId(message.flowId())
                .sagaId(sagaId)
                .replacementId(new ReplacementId(payload.replacementId()))
                .collectionId(new CollectionId(payload.collectionId()))
                .revision(payload.revision())
                .build();
    }
}
