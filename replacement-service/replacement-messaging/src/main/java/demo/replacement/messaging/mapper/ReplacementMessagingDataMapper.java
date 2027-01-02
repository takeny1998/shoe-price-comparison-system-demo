package demo.replacement.messaging.mapper;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.outbox.model.collection.ReplacementApprovalEventPayload;
import demo.replacement.application.outbox.model.market.UpdateCancellationEventPayload;
import demo.replacement.application.outbox.model.market.UpdateConfirmEventPayload;
import demo.replacement.application.outbox.model.market.UpdateEventPayload;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class ReplacementMessagingDataMapper {
    public MarketMessages.UpdateRequest toUpdateRequest(final UpdateEventPayload payload) {
        return MarketMessages.UpdateRequest.builder()
                .replacementId(payload.replacementId())
                .productId(payload.productId())
                .itemId(payload.itemId())
                .marketCode(payload.marketCode())
                .tradeType(payload.tradeType().name())
                .price(payload.price())
                .revision(payload.revision())
                .collectedAt(payload.collectedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public MarketMessages.CancellationRequest toCancellationRequest(final UpdateCancellationEventPayload payload) {
        return new MarketMessages.CancellationRequest(payload.replacementId());
    }

    public MarketMessages.ConfirmRequest toConfirmRequest(final UpdateConfirmEventPayload payload) {
        return new MarketMessages.ConfirmRequest(payload.replacementId());
    }

    public CollectionMessages.ApprovalRequest toApprovalRequest(final ReplacementApprovalEventPayload payload) {
        return CollectionMessages.ApprovalRequest.builder()
                .replacementId(payload.replacementId())
                .collectionId(payload.collectionId())
                .revision(payload.revision())
                .cancellation(false)
                .build();
    }

    public ReplacementMessageListener.CreationRequest toCreationRequest(
            final MessageEnvelope<CollectionMessages.ReplacementRequest> message) {
        final CollectionMessages.ReplacementRequest payload = message.payload();
        return ReplacementMessageListener.CreationRequest.builder()
                .flowId(message.flowId())
                .productId(new ProductId(payload.productId()))
                .collectionId(new CollectionId(payload.collectionId()))
                .revision(payload.revision())
                .marketCode(payload.marketCode())
                .tradeType(
                        switch (payload.tradeType()) {
                            case "BUYING" -> TradeType.BUYING;
                            case "SELLING" -> TradeType.SELLING;
                            case null, default ->
                                    throw new ReplacementMessagingException("알 수 없는 거래 방향입니다.");
                        })
                .itemId(new ItemId(payload.itemId()))
                .price(payload.price())
                .collectedAt(payload.collectedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public ReplacementMessageListener.UpdateResponse toUpdateResponse(
            final MessageEnvelope<MarketMessages.UpdateResponse> message, final UUID sagaId) {
        final MarketMessages.UpdateResponse payload = message.payload();
        final UpdateStatus status = switch (payload.status()) {
            case "COMPLETED" -> UpdateStatus.COMPLETED;
            case "FAILED" -> UpdateStatus.FAILED;
            case "CANCELLED" -> UpdateStatus.CANCELLED;
            case null, default -> throw new ReplacementMessagingException("알 수 없는 변경 응답 상태입니다.");
        };
        return ReplacementMessageListener.UpdateResponse.builder()
                .sagaId(sagaId)
                .replacementId(new ReplacementId(payload.replacementId()))
                .updateId(payload.updateId())
                .status(status)
                .failures(payload.failures())
                .build();
    }

    public ReplacementMessageListener.ApprovalResponse toApprovalResponse(
            final MessageEnvelope<CollectionMessages.ApprovalResponse> message, final UUID sagaId) {
        final CollectionMessages.ApprovalResponse payload = message.payload();
        if (payload.cancellation() || "CANCELLED".equals(payload.status())) {
            throw new ReplacementMessagingException("교체 승인 요청의 취소 응답은 예상되지 않습니다.");
        }

        final boolean approved = switch (payload.status()) {
            case "APPROVED" -> true;
            case "FAILED" -> false;
            case null, default -> throw new ReplacementMessagingException("알 수 없는 승인 응답 상태입니다.");
        };
        return ReplacementMessageListener.ApprovalResponse.builder()
                .sagaId(sagaId)
                .replacementId(new ReplacementId(payload.replacementId()))
                .approved(approved)
                .failures(payload.failures())
                .build();
    }
}
