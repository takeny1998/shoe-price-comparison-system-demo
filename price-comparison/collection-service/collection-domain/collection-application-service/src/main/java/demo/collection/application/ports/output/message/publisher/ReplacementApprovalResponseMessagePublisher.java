package demo.collection.application.ports.output.message.publisher;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ReplacementApprovalResponseMessagePublisher {
    void publish(ReplacementOutboxMessage message, BiConsumer<ReplacementOutboxMessage, OutboxStatus> callback);
}
