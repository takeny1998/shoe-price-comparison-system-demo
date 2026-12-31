package demo.collection.messaging.publisher.memory;

import demo.collection.application.outbox.model.replacement.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.ports.output.message.publisher.ReplacementApprovalResponseMessagePublisher;
import demo.collection.messaging.mapper.CollectionMessagingDataMapper;
import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

@RequiredArgsConstructor
public final class ReplacementApprovalResponseMemoryPublisher implements ReplacementApprovalResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;

    private final CollectionMessagingDataMapper mapper;

    @Override
    public void publish(final ReplacementOutboxMessage message,
                        final BiConsumer<ReplacementOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(
                message,
                callback,
                () ->
                        transport.accept(
                                new MessageEnvelope<>(
                                        message.messageId(),
                                        message.flowId(),
                                        message.sagaId(),
                                        mapper.toApprovalResponse(
                                                OutboxJson.read(
                                                        message.payload(),
                                                        ApprovalResponse.class)))));
    }
}
