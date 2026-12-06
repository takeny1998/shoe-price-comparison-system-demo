package demo.product.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ProfitResponse;
import demo.product.application.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductProfitCalculationResponseMemoryPublisher implements ProductProfitCalculationResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductMessagingDataMapper mapper = new ProductMessagingDataMapper();

    @Override
    public void publish(final ProductOutboxMessage<ProfitResponse> message, final BiConsumer<ProductOutboxMessage<?>, OutboxStatus> callback) {
        MemoryPublication.send(message, callback, () -> {
            transport.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId().orElse(null), mapper.toProfitCalculationResponse(message.payload())));
        });
    }
}
