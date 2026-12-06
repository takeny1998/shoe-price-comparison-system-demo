package demo.product.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.common.messaging.MessageEnvelope;
import demo.product.application.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductProfitCalculationResponseMemoryPublisher implements ProductProfitCalculationResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductMessagingDataMapper mapper = new ProductMessagingDataMapper();

    @Override
    public void publish(final Transmission<ProfitResponse> message, final BiConsumer<Transmission<?>, OutboxStatus> callback) {
        MemoryPublication.send(message, callback, () -> {
            transport.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId().orElse(null), mapper.toProfitCalculationResponse(message.payload())));
        });
    }
}
