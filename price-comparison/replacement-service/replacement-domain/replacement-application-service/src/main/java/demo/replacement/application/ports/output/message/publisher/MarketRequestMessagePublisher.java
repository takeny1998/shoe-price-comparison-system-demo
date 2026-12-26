package demo.replacement.application.ports.output.message.publisher;

import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface MarketRequestMessagePublisher {
    void publish(MarketOutboxMessage message, BiConsumer<MarketOutboxMessage, OutboxStatus> callback);
}
