package demo.market.messaging.mapper;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.messaging.MarketMessages;
import demo.common.messaging.MarketMessages.UpdateResponse;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.outbox.model.notification.ProfitFoundEventPayload;
import demo.market.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.market.application.ports.input.message.listener.MarketMessageListener;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public final class MarketMessagingDataMapper {
    public demo.common.messaging.MarketMessages.UpdateResponse toUpdateResponse(
            final UpdateResponseEventPayload payload) {
        return UpdateResponse.builder()
                .replacementId(payload.replacementId())
                .updateId(payload.updateId())
                .status(payload.status().name())
                .failures(payload.failures())
                .build();
    }

    public MarketMessageListener.ConfirmRequest toConfirmRequest(
            final MessageEnvelope<MarketMessages.ConfirmRequest> message, final UUID sagaId) {
        return MarketMessageListener.ConfirmRequest.builder()
                .flowId(message.flowId())
                .sagaId(sagaId)
                .replacementId(new ReplacementId(message.payload().replacementId()))
                .build();
    }

    public MarketMessages.ProfitFound toProfitFound(final ProfitFoundEventPayload payload) {
        return MarketMessages.ProfitFound.builder()
                .profitId(payload.profitId())
                .buyingPrice(payload.buyingPrice())
                .sellingPrice(payload.sellingPrice())
                .build();
    }
}
