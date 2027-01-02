package demo.market.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.outbox.model.notification.NotificationOutboxMessage;
import demo.market.application.outbox.model.notification.ProfitFoundEventPayload;
import demo.market.application.ports.output.message.publisher.ProfitFoundMessagePublisher;
import demo.market.messaging.mapper.MarketMessagingDataMapper;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.function.BiConsumer;

@RequiredArgsConstructor
@Component
public final class ProfitFoundMemoryPublisher implements ProfitFoundMessagePublisher {
    private final MessageBus bus;

    private final MarketMessagingDataMapper mapper;

    @Override
    public void publish(
            final NotificationOutboxMessage message,
            final BiConsumer<NotificationOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(
                message,
                callback,
                () -> bus.enqueue(
                        new MessageEnvelope<>(
                                message.messageId(),
                                message.flowId(),
                                null,
                                mapper.toProfitFound(
                                        OutboxJson.read(message.payload(), ProfitFoundEventPayload.class)))));
    }
}
