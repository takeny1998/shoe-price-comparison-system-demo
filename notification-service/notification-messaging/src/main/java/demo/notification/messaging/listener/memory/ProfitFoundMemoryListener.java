package demo.notification.messaging.listener.memory;

import demo.common.messaging.MarketMessages.ProfitFound;
import demo.common.messaging.MessageEnvelope;
import demo.notification.application.ports.input.message.listener.NotificationMessageListener;
import demo.notification.messaging.mapper.NotificationMessagingDataMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class ProfitFoundMemoryListener {
    private final NotificationMessageListener requests;

    private final NotificationMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<ProfitFound> message) {
        requests.request(mapper.toMarketPrices(message.payload()));
    }
}
