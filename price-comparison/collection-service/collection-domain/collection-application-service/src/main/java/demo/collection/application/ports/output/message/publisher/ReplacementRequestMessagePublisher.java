package demo.collection.application.ports.output.message.publisher;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ProductReplacementEventPayload;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ReplacementRequestMessagePublisher {
    void publish(ReplacementOutboxMessage<ProductReplacementEventPayload> message, BiConsumer<ReplacementOutboxMessage<?>, OutboxStatus> callback);
}
