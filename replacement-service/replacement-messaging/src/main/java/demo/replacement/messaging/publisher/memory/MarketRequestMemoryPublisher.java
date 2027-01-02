package demo.replacement.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageBus;
import demo.common.messaging.MessageEnvelope;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.model.market.UpdateCancellationEventPayload;
import demo.replacement.application.outbox.model.market.UpdateConfirmEventPayload;
import demo.replacement.application.outbox.model.market.UpdateEventPayload;
import demo.replacement.application.ports.output.message.publisher.MarketRequestMessagePublisher;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.function.BiConsumer;

@RequiredArgsConstructor
@Component
public final class MarketRequestMemoryPublisher implements MarketRequestMessagePublisher {
    private final MessageBus bus;

    private final ReplacementMessagingDataMapper mapper;

    @Override
    public void publish(
            final MarketOutboxMessage message,
            final BiConsumer<MarketOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(
                message,
                callback,
                () -> {
                    final Object payload =
                            switch (message.type()) {
                                case MarketOutboxMessage.UPDATE ->
                                        mapper.toUpdateRequest(
                                                OutboxJson.read(
                                                        message.payload(),
                                                        UpdateEventPayload.class));
                                case MarketOutboxMessage.CANCELLATION ->
                                        mapper.toCancellationRequest(
                                                OutboxJson.read(
                                                        message.payload(),
                                                        UpdateCancellationEventPayload.class));
                                case MarketOutboxMessage.CONFIRM ->
                                        mapper.toConfirmRequest(
                                                OutboxJson.read(
                                                        message.payload(),
                                                        UpdateConfirmEventPayload.class));
                                default ->
                                        throw new ReplacementMessagingException(
                                                "알 수 없는 시장 요청 유형입니다.");
                            };
                    bus.enqueue(
                            new MessageEnvelope<>(
                                    message.messageId(),
                                    message.flowId(),
                                    message.sagaId(),
                                    payload));
                });
    }
}
