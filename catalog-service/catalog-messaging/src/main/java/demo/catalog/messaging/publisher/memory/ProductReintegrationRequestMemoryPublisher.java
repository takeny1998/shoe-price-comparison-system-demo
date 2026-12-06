package demo.catalog.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.catalog.application.ports.output.message.publisher.ProductReintegrationRequestPublisher;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import demo.catalog.messaging.mapper.ProductReintegrationRequestMessagingDataMapper;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.CatalogInterpretation;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductReintegrationRequestMemoryPublisher implements ProductReintegrationRequestPublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductReintegrationRequestMessagingDataMapper mapper = new ProductReintegrationRequestMessagingDataMapper();

    @Override
    public void publish(final InterpretationRequest message, final BiConsumer<InterpretationRequest, OutboxStatus> callback) {
        MemoryPublication.send(message, callback, () -> {
            final CatalogInterpretation payload = mapper.toCatalogInterpretation(message);
            transport.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), null, payload));
        });
    }
}
