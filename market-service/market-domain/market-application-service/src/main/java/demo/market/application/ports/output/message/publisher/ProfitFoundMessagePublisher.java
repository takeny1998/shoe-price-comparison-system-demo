package demo.market.application.ports.output.message.publisher;

import demo.market.application.outbox.model.notification.NotificationOutboxMessage;
import demo.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface ProfitFoundMessagePublisher {
    void publish(NotificationOutboxMessage message, BiConsumer<NotificationOutboxMessage, OutboxStatus> callback);
}
