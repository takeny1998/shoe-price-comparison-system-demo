package demo.integration.messaging.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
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
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Approval;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Contribution;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Release;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.messaging.exception.IntegrationMessagingException;
import java.util.UUID;

public final class IntegrationMessagingDataMapper {
    public OpportunityMessages.ContributionRequest toContributionRequest(final Contribution payload) {
        return new OpportunityMessages.ContributionRequest(payload.integrationId().value(),
                payload.productId().value(), payload.observationId().value(), payload.revision(),
                payload.market().marketCode(), payload.market().marketProductCode(), payload.entry().value(),
                payload.sellingPrice().map(Money::amount).orElse(null),
                payload.buyingPrice().map(Money::amount).orElse(null), payload.observedAt(),
                payload.integratedAt(), payload.validUntil());
    }

    public ProductMessages.ApprovalRequest toApprovalRequest(final Approval payload) {
        return new ProductMessages.ApprovalRequest(payload.integrationId().value(),
                payload.observationId().value(), payload.revision(), false);
    }

    public OpportunityMessages.CancellationRequest toCancellationRequest(final Cancellation payload) {
        return new OpportunityMessages.CancellationRequest(payload.integrationId().value());
    }

    public OpportunityMessages.ReleaseRequest toReleaseRequest(final Release payload) {
        return new OpportunityMessages.ReleaseRequest(payload.integrationId().value());
    }

    public IntegrationMessageListener.CreationRequest toCreationRequest(final MessageEnvelope<ProductMessages.IntegrationCreation> message) {
        final IntegrationCreation payload = message.payload();
        return new IntegrationMessageListener.CreationRequest(message.flowId(),
                new ProductId(payload.productId()), new ObservationId(payload.observationId()), payload.revision(),
                new ProductMarketId(payload.marketCode(), payload.marketProductCode()), switch (payload.tradeType()) {
                    case "BUYING" -> TradeType.BUYING;
                    case "SELLING" -> TradeType.SELLING;
                    case null, default -> throw new IntegrationMessagingException("알 수 없는 거래 방향입니다.");
                },
                new CatalogEntryId(payload.catalogEntryId()), new Money(payload.price()),
                payload.observedAt(), payload.validUntil());
    }

    public IntegrationMessageListener.ContributionResponse toContributionResponse(final MessageEnvelope<OpportunityMessages.ContributionResponse> message, final UUID sagaId) {
        final demo.common.messaging.OpportunityMessages.ContributionResponse payload = message.payload();
        return new IntegrationMessageListener.ContributionResponse(
                sagaId,
                new IntegrationId(payload.integrationId()), payload.contributionId(), switch (payload.status()) {
                    case "COMPLETED" -> ContributionStatus.COMPLETED;
                    case "FAILED" -> ContributionStatus.FAILED;
                    case "CANCELLED" -> ContributionStatus.CANCELLED;
                    case null, default -> throw new IntegrationMessagingException("알 수 없는 기여 응답 상태입니다.");
                }, payload.failures());
    }

    public IntegrationMessageListener.ApprovalResponse toApprovalResponse(final MessageEnvelope<ProductMessages.ApprovalResponse> message, final UUID sagaId) {
        final demo.common.messaging.ProductMessages.ApprovalResponse payload = message.payload();
        return new IntegrationMessageListener.ApprovalResponse(
                sagaId,
                new IntegrationId(payload.integrationId()), switch (payload.status()) {
                    case "APPROVED" -> IntegrationApprovalStatus.APPROVED;
                    case "FAILED" -> IntegrationApprovalStatus.FAILED;
                    case "CANCELLED" -> IntegrationApprovalStatus.CANCELLED;
                    case null, default -> throw new IntegrationMessagingException("알 수 없는 승인 응답 상태입니다.");
                }, payload.failures());
    }
}
