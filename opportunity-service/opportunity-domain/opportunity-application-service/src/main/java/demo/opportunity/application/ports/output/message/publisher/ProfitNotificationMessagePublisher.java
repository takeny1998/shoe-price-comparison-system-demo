package demo.opportunity.application.ports.output.message.publisher;

import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;

public interface ProfitNotificationMessagePublisher {
    void publish(NotificationOutboxMessage message);
}
