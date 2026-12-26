package demo.replacement.application.ports.output.message.publisher;

import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface CollectionRequestMessagePublisher {
    void publish(CollectionOutboxMessage message, BiConsumer<CollectionOutboxMessage, OutboxStatus> callback);
}
