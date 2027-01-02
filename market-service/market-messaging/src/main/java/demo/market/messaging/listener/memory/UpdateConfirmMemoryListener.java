package demo.market.messaging.listener.memory;

import demo.common.messaging.MarketMessages;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.message.listener.MarketMessageListener;
import demo.market.messaging.exception.MarketMessagingException;
import demo.market.messaging.mapper.MarketMessagingDataMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class UpdateConfirmMemoryListener {
    private final MarketMessageListener listener;

    private final MarketMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<MarketMessages.ConfirmRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new MarketMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }

        listener.confirmUpdate(mapper.toConfirmRequest(message, sagaId));
    }
}
