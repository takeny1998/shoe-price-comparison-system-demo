package demo.opportunity.messaging.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;
import demo.opportunity.messaging.exception.OpportunityMessagingException;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.OpportunityMessages;
import demo.common.messaging.OpportunityMessages.ContributionRequest;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import java.util.UUID;

public final class ContributionMessagingDataMapper {
    public OpportunityMessageListener.ContributionRequest toContributionRequest(final OpportunityMessages.ContributionRequest payload, final UUID flowId, final UUID sagaId) {
        return OpportunityMessageListener.ContributionRequest.builder()
                .flowId(flowId)
                .sagaId(sagaId)
                .integrationId(new ReplacementId(payload.replacementId()))
                .productId(new ProductId(payload.productId()))
                .revision(payload.revision())
                .marketCode(payload.marketCode())
                .entryId(new ItemId(payload.itemId()))
                .tradeType(switch (payload.tradeType()) {
                    case "BUYING" -> TradeType.BUYING;
                    case "SELLING" -> TradeType.SELLING;
                    case null, default -> throw new OpportunityMessagingException("알 수 없는 거래 방향입니다.");
                })
                .price(new Money(payload.price()))
                .authorityAt(payload.collectedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public OpportunityMessageListener.CancellationRequest toCancellationRequest(final UUID integrationId, final UUID flowId, final UUID sagaId) {
        return OpportunityMessageListener.CancellationRequest.builder()
                .flowId(flowId)
                .sagaId(sagaId)
                .integrationId(new ReplacementId(integrationId))
                .build();
    }
}
