package kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionOutboxMessage;

import java.util.function.BiConsumer;

public interface ProductCreationResponseMessagePublisher {

    void publish(@NonNull CollectionOutboxMessage message, @NonNull BiConsumer<CollectionOutboxMessage, OutboxStatus> outboxCallback);

}
