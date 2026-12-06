package demo.integration.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.integration.application.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;
import demo.integration.messaging.mapper.IntegrationCreateResponseMessagingDataMapper;
import demo.integration.messaging.message.CreationResponseMessage;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationCreateResponseMemoryPublisher implements IntegrationCreateResponseMessagePublisher {
    private final Consumer<CreationResponseMessage> transport;
    private final IntegrationCreateResponseMessagingDataMapper mapper = new IntegrationCreateResponseMessagingDataMapper();

    @Override
    public void publish(final CreationResponse response, final BiConsumer<CreationResponse, OutboxStatus> callback) {
        MemoryPublication.send(response, callback, () -> {
            transport.accept(mapper.toCreationResponseMessage(response));
        });
    }
}
