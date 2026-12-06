package demo.opportunity.application.ports.output.message.publisher;

import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProfitNotificationMessagePublisher {
    void publish(NotificationOutboxMessage message, BiConsumer<NotificationOutboxMessage, OutboxStatus> callback);
}
