package kr.system.reselling.shoes.service.catalog.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;

import java.util.function.BiConsumer;

public interface ProductReintegrationRequestPublisher {

    void publish(
            @NonNull ProductOutboxMessage message,
            @NonNull BiConsumer<ProductOutboxMessage, OutboxStatus> callback);
}
