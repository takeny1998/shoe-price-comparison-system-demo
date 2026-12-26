package demo.market.application.ports.output.message.publisher;

import demo.market.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface UpdateResponseMessagePublisher {
    void publish(ReplacementOutboxMessage response, BiConsumer<ReplacementOutboxMessage, OutboxStatus> callback);
}
