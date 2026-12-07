package demo.catalog.application.ports.output.message.publisher;

import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProductReintegrationRequestPublisher {
    void publish(ProductOutboxMessage message, BiConsumer<ProductOutboxMessage, OutboxStatus> callback);
}
