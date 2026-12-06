package demo.opportunity.application.outbox.scheduler.notification;

import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.ports.output.message.publisher.ProfitNotificationMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationOutboxScheduler implements OutboxScheduler {
    private final NotificationOutboxHelper outboxHelper;
    private final ProfitNotificationMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final NotificationOutboxMessage message : outboxHelper.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(message, outboxHelper::updateOutboxMessage);
        }
    }
}
