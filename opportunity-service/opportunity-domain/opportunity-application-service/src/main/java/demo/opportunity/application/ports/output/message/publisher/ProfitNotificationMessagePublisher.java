package demo.opportunity.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;

public interface ProfitNotificationMessagePublisher {
    void publish(NotificationOutboxMessage message, BiConsumer<NotificationOutboxMessage, OutboxStatus> callback);
}
