package demo.integration.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.common.messaging.MessageEnvelope;
import demo.integration.application.ports.output.message.publisher.ContributionCancellationRequestMessagePublisher;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Cancellation;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionCancellationRequestMemoryPublisher implements ContributionCancellationRequestMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final IntegrationMessagingDataMapper mapper = new IntegrationMessagingDataMapper();

    @Override
    public void publish(final Transmission<Cancellation> message, final BiConsumer<Transmission<?>, OutboxStatus> callback) {
        MemoryPublication.send(message, callback, () -> {
            transport.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId(), mapper.toCancellationRequest(message.payload())));
        });
    }
}
