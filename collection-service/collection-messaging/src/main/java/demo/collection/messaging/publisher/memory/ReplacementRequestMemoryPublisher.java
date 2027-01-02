package demo.collection.messaging.publisher.memory;

import demo.collection.application.outbox.model.replacement.ProductReplacementEventPayload;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.ports.output.message.publisher.ReplacementRequestMessagePublisher;
import demo.collection.messaging.mapper.CollectionMessagingDataMapper;
import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.function.BiConsumer;

@RequiredArgsConstructor
@Component
public final class ReplacementRequestMemoryPublisher implements ReplacementRequestMessagePublisher {
    private final MessageBus bus;

    private final CollectionMessagingDataMapper mapper;

    @Override
    public void publish(final ReplacementOutboxMessage message,
                        final BiConsumer<ReplacementOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(
                message,
                callback,
                () ->
                        bus.enqueue(
                                new MessageEnvelope<>(
                                        message.messageId(),
                                        message.flowId(),
                                        message.sagaId(),
                                        mapper.toReplacementRequest(
                                                OutboxJson.read(
                                                        message.payload(),
                                                        ProductReplacementEventPayload.class)))));
    }
}
