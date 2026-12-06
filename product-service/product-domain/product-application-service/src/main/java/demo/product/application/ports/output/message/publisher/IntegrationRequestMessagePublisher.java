package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.IntegrationRequest;
import java.util.function.BiConsumer;

public interface IntegrationRequestMessagePublisher {
    void publish(ProductOutboxMessage<IntegrationRequest> message, BiConsumer<ProductOutboxMessage<?>, OutboxStatus> callback);
}
