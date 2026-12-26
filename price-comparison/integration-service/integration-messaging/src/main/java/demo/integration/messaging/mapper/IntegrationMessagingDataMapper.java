package demo.integration.messaging.mapper;

import java.util.Optional;
import demo.common.messaging.OpportunityMessages.ContributionAction;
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
import demo.common.messaging.CollectionMessages.ReplacementRequest;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Contribution;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Payload;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Release;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.messaging.exception.IntegrationMessagingException;
import java.util.UUID;

public final class IntegrationMessagingDataMapper {
    public OpportunityMessages.ContributionCommand toContributionCommand(final Payload payload) {
        return switch (payload) {
            case Contribution contribution -> OpportunityMessages.ContributionCommand.builder()
                    .integrationId(contribution.integrationId().value())
                    .action(ContributionAction.PENDING)
                    .contribution(Optional.of(toContributionRequest(contribution)))
                    .build();
            case Cancellation cancellation -> OpportunityMessages.ContributionCommand.builder()
                    .integrationId(cancellation.integrationId().value())
                    .action(ContributionAction.CANCELLING)
                    .contribution(Optional.empty())
                    .build();
        };
    }

    private OpportunityMessages.ContributionRequest toContributionRequest(final Contribution payload) {
        return OpportunityMessages.ContributionRequest.builder()
                .integrationId(payload.integrationId().value())
                .productId(payload.productId().value())
                .observationId(payload.observationId().value())
                .revision(payload.revision())
                .marketCode(payload.marketCode())
                .entryId(payload.entry().value())
                .sellingPrice(payload.sellingPrice().map(Money::amount).orElse(null))
                .buyingPrice(payload.buyingPrice().map(Money::amount).orElse(null))
                .authorityAt(payload.observedAt())
                .integratedAt(payload.integratedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public CollectionMessages.ApprovalRequest toApprovalRequest(final Approval payload) {
        return CollectionMessages.ApprovalRequest.builder()
                .replacementId(payload.integrationId().value())
                .collectionId(payload.observationId().value())
                .revision(payload.revision())
                .cancellation(false)
                .build();
    }

    public OpportunityMessages.ReleaseRequest toReleaseRequest(final Release payload) {
        return OpportunityMessages.ReleaseRequest.builder()
                .integrationId(payload.integrationId().value())
                .build();
    }

    public IntegrationMessageListener.CreationRequest toCreationRequest(final MessageEnvelope<CollectionMessages.ReplacementRequest> message) {
        final ReplacementRequest payload = message.payload();
        return IntegrationMessageListener.CreationRequest.builder()
                .flowId(message.flowId())
                .productId(new ProductId(payload.productId()))
                .observationId(new CollectionId(payload.collectionId()))
                .revision(payload.revision())
                .marketCode(payload.marketCode())
                .tradeType(switch (payload.tradeType()) {
                        case "BUYING" -> TradeType.BUYING;
                        case "SELLING" -> TradeType.SELLING;
                        case null, default -> throw new IntegrationMessagingException("알 수 없는 거래 방향입니다.");
                    })
                .entryId(new ItemId(payload.itemId()))
                .price(new Money(payload.price()))
                .observedAt(payload.collectedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public IntegrationMessageListener.ContributionResponse toContributionResponse(final MessageEnvelope<OpportunityMessages.ContributionResponse> message, final UUID sagaId) {
        final demo.common.messaging.OpportunityMessages.ContributionResponse payload = message.payload();
        return IntegrationMessageListener.ContributionResponse.builder()
                .sagaId(sagaId)
                .integrationId(new ReplacementId(payload.integrationId()))
                .contributionId(payload.contributionId())
                .contributionStatus(switch (payload.status()) {
                        case "COMPLETED" -> ContributionStatus.COMPLETED;
                        case "FAILED" -> ContributionStatus.FAILED;
                        case "CANCELLED" -> ContributionStatus.CANCELLED;
                        case null, default -> throw new IntegrationMessagingException("알 수 없는 기여 응답 상태입니다.");
                    })
                .failures(payload.failures())
                .build();
    }

    public IntegrationMessageListener.ApprovalResponse toApprovalResponse(final MessageEnvelope<CollectionMessages.ApprovalResponse> message, final UUID sagaId) {
        final demo.common.messaging.CollectionMessages.ApprovalResponse payload = message.payload();
        return IntegrationMessageListener.ApprovalResponse.builder()
                .sagaId(sagaId)
                .integrationId(new ReplacementId(payload.replacementId()))
                .acceptanceStatus(switch (payload.status()) {
                        case "APPROVED" -> ReplacementApprovalStatus.APPROVED;
                        case "FAILED" -> ReplacementApprovalStatus.FAILED;
                        case "CANCELLED" -> ReplacementApprovalStatus.CANCELLED;
                        case null, default -> throw new IntegrationMessagingException("알 수 없는 승인 응답 상태입니다.");
                    })
                .failures(payload.failures())
                .build();
    }
}
