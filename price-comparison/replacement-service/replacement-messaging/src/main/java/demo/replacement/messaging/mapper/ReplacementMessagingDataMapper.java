package demo.replacement.messaging.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.CollectionMessages;
import demo.replacement.application.outbox.model.market.UpdateEventPayload;
import demo.replacement.application.outbox.model.market.UpdateCancellationEventPayload;
import demo.replacement.application.outbox.model.market.UpdateConfirmEventPayload;
import demo.replacement.application.outbox.model.collection.ReplacementApprovalEventPayload;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import java.util.UUID;

public final class ReplacementMessagingDataMapper {
    public OpportunityMessages.ContributionRequest toUpdateRequest(final UpdateEventPayload payload) {
        return OpportunityMessages.ContributionRequest.builder()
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

    public OpportunityMessages.CancellationRequest toCancellationRequest(final UpdateCancellationEventPayload payload) {
        return new OpportunityMessages.CancellationRequest(payload.replacementId());
    }

    public OpportunityMessages.ReleaseRequest toConfirmRequest(final UpdateConfirmEventPayload payload) {
        return new OpportunityMessages.ReleaseRequest(payload.replacementId());
    }

    public CollectionMessages.ApprovalRequest toApprovalRequest(final ReplacementApprovalEventPayload payload) {
        return CollectionMessages.ApprovalRequest.builder()
                .replacementId(payload.replacementId())
                .collectionId(payload.collectionId())
                .revision(payload.revision())
                .cancellation(false)
                .build();
    }

    public ReplacementMessageListener.CreationRequest toCreationRequest(final MessageEnvelope<CollectionMessages.ReplacementRequest> message) {
        final CollectionMessages.ReplacementRequest payload = message.payload();
        return ReplacementMessageListener.CreationRequest.builder()
                .flowId(message.flowId())
                .productId(new ProductId(payload.productId()))
                .collectionId(new CollectionId(payload.collectionId()))
                .revision(payload.revision())
                .marketCode(payload.marketCode())
                .tradeType(switch (payload.tradeType()) {
                    case "BUYING" -> TradeType.BUYING;
                    case "SELLING" -> TradeType.SELLING;
                    case null, default -> throw new ReplacementMessagingException("알 수 없는 거래 방향입니다.");
                })
                .itemId(new ItemId(payload.itemId()))
                .price(new Money(payload.price()))
                .collectedAt(payload.collectedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public ReplacementMessageListener.UpdateResponse toUpdateResponse(
            final MessageEnvelope<OpportunityMessages.ContributionResponse> message, final UUID sagaId) {
        final OpportunityMessages.ContributionResponse payload = message.payload();
        final ContributionStatus status = switch (payload.status()) {
            case "COMPLETED" -> ContributionStatus.COMPLETED;
            case "FAILED" -> ContributionStatus.FAILED;
            case "CANCELLED" -> ContributionStatus.CANCELLED;
            case null, default -> throw new ReplacementMessagingException("알 수 없는 변경 응답 상태입니다.");
        };
        return new ReplacementMessageListener.UpdateResponse(sagaId, new ReplacementId(payload.replacementId()),
                payload.updateId(), status, payload.failures());
    }

    public ReplacementMessageListener.ApprovalResponse toApprovalResponse(
            final MessageEnvelope<CollectionMessages.ApprovalResponse> message, final UUID sagaId) {
        final CollectionMessages.ApprovalResponse payload = message.payload();
        final ReplacementApprovalStatus status = switch (payload.status()) {
            case "APPROVED" -> ReplacementApprovalStatus.APPROVED;
            case "FAILED" -> ReplacementApprovalStatus.FAILED;
            case "CANCELLED" -> ReplacementApprovalStatus.CANCELLED;
            case null, default -> throw new ReplacementMessagingException("알 수 없는 승인 응답 상태입니다.");
        };
        return new ReplacementMessageListener.ApprovalResponse(sagaId, new ReplacementId(payload.replacementId()), status, payload.failures());
    }
}
