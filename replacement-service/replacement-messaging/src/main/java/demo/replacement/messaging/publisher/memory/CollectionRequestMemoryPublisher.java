package demo.replacement.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.collection.ReplacementApprovalEventPayload;
import demo.replacement.application.ports.output.message.publisher.CollectionRequestMessagePublisher;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;

import lombok.RequiredArgsConstructor;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

@RequiredArgsConstructor
public final class CollectionRequestMemoryPublisher implements CollectionRequestMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;

    private final ReplacementMessagingDataMapper mapper;

    @Override
    public void publish(
            final CollectionOutboxMessage message,
            final BiConsumer<CollectionOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(message, callback, () -> transport.accept(new MessageEnvelope<>(
                message.messageId(), message.flowId(), message.sagaId(),
                mapper.toApprovalRequest(OutboxJson.read(message.payload(), ReplacementApprovalEventPayload.class)))));
    }
}
