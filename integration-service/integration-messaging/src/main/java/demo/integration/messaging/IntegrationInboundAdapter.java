package demo.integration.messaging;

import demo.integration.messaging.exception.IntegrationMessagingException;
import java.util.UUID;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.ProductMessages;
import demo.common.messaging.ProductMessages.IntegrationCreation;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationInboundAdapter {
    private final IntegrationMessageListener listener;

    public void receiveCreation(final MessageEnvelope<ProductMessages.IntegrationCreation> message) {
        final IntegrationCreation payload = message.payload();
        listener.createIntegration(new IntegrationMessageListener.CreationRequest(message.flowId(),
                new ProductId(payload.productId()), new ObservationId(payload.observationId()), payload.revision(),
                new ProductMarketId(payload.marketCode(), payload.marketProductCode()), switch (payload.tradeType()) {
                    case "BUYING" -> TradeType.BUYING;
                    case "SELLING" -> TradeType.SELLING;
                    case null, default -> throw new IntegrationMessagingException("알 수 없는 거래 방향입니다.");
                },
                new CatalogEntryId(payload.catalogEntryId()), new Money(payload.price()),
                payload.observedAt(), payload.validUntil()));
    }

    public void receiveContribution(final MessageEnvelope<OpportunityMessages.ContributionResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new IntegrationMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final demo.common.messaging.OpportunityMessages.ContributionResponse payload = message.payload();
        final demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ContributionResponse response = new IntegrationMessageListener.ContributionResponse(
                sagaId,
                new IntegrationId(payload.integrationId()), payload.contributionId(), payload.failures());
        switch (payload.status()) {
            case "COMPLETED" -> listener.onContributionCompleted(response);
            case "FAILED" -> listener.onContributionFailed(response);
            case "CANCELLED" -> listener.onContributionCancelled(response);
            case null, default -> throw new IntegrationMessagingException("알 수 없는 기여 응답 상태입니다.");
        }
    }

    public void receiveApproval(final MessageEnvelope<ProductMessages.ApprovalResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new IntegrationMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final demo.common.messaging.ProductMessages.ApprovalResponse payload = message.payload();
        final demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse response = new IntegrationMessageListener.ApprovalResponse(
                sagaId,
                new IntegrationId(payload.integrationId()), payload.failures());
        switch (payload.status()) {
            case "APPROVED" -> listener.onIntegrationApproved(response);
            case "FAILED" -> listener.onIntegrationFailed(response);
            case "CANCELLED" -> listener.onIntegrationCancelled(response);
            case null, default -> throw new IntegrationMessagingException("알 수 없는 승인 응답 상태입니다.");
        }
    }
}
