package demo.market.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.market.application.outbox.model.replacement.UpdateResponseEventPayload;
import demo.market.application.ports.output.message.publisher.UpdateResponseMessagePublisher;
import demo.market.messaging.mapper.MarketMessagingDataMapper;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

@RequiredArgsConstructor
public final class UpdateResponseMemoryPublisher implements UpdateResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;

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
                    transport.accept(
                            new MessageEnvelope<>(
                                    response.messageId(),
                                    response.flowId(),
                                    response.sagaId(),
                                    payload));
                });
    }
}
