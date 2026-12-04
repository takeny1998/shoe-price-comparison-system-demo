package kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.CatalogOutboxMessage;

import java.util.function.BiConsumer;

public interface ResolutionCreatedMessagePublisher {

    void publish(
            @NonNull CatalogOutboxMessage message,
            @NonNull BiConsumer<CatalogOutboxMessage, OutboxStatus> callback);
}
