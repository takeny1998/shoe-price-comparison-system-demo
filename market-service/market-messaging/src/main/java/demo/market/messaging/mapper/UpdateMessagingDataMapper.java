package demo.market.messaging.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.MarketMessages;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.messaging.exception.MarketMessagingException;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class UpdateMessagingDataMapper {
    public MarketMessageListener.UpdateRequest toUpdateRequest(
            final MarketMessages.UpdateRequest payload, final UUID flowId, final UUID sagaId) {
        return MarketMessageListener.UpdateRequest.builder()
                .flowId(flowId)
                .sagaId(sagaId)
                .replacementId(new ReplacementId(payload.replacementId()))
                .productId(new ProductId(payload.productId()))
                .revision(payload.revision())
                .marketCode(payload.marketCode())
                .itemId(new ItemId(payload.itemId()))
                .tradeType(switch (payload.tradeType()) {
                    case "BUYING" -> TradeType.BUYING;
                    case "SELLING" -> TradeType.SELLING;
                    case null, default -> throw new MarketMessagingException("알 수 없는 거래 방향입니다.");
                })
                .price(payload.price())
                .collectedAt(payload.collectedAt())
                .validUntil(payload.validUntil())
                .build();
    }

    public MarketMessageListener.CancellationRequest toCancellationRequest(
            final UUID replacementId, final UUID flowId, final UUID sagaId) {
        return MarketMessageListener.CancellationRequest.builder()
                .flowId(flowId)
                .sagaId(sagaId)
                .replacementId(new ReplacementId(replacementId))
                .build();
    }
}
