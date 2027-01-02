package demo.market.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.market.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.market.application.ports.output.message.publisher.UpdateResponseMessagePublisher;
import demo.market.messaging.mapper.MarketMessagingDataMapper;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.function.BiConsumer;

@RequiredArgsConstructor
@Component
public final class UpdateResponseMemoryPublisher implements UpdateResponseMessagePublisher {
    private final MessageBus bus;

    private final MarketMessagingDataMapper mapper;

    @Override
    public void publish(
            final ReplacementOutboxMessage response,
            final BiConsumer<ReplacementOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(
                response,
                callback,
                () -> {
                    final demo.common.messaging.MarketMessages.UpdateResponse payload =
                            mapper.toUpdateResponse(
                                    OutboxJson.read(
                                            response.payload(), UpdateResponseEventPayload.class));
                    bus.enqueue(
                            new MessageEnvelope<>(
                                    response.messageId(),
                                    response.flowId(),
                                    response.sagaId(),
                                    payload));
                });
    }
}
