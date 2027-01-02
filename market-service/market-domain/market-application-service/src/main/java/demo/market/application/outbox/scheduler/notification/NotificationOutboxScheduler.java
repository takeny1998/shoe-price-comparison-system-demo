package demo.market.application.outbox.scheduler.notification;

import demo.market.application.outbox.model.notification.NotificationOutboxMessage;
import demo.market.application.ports.output.message.publisher.ProfitFoundMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class NotificationOutboxScheduler implements OutboxScheduler {
    private final NotificationOutboxHelper outboxHelper;

    private final ProfitFoundMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final NotificationOutboxMessage message : outboxHelper.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(message, outboxHelper::updateOutboxStatus);
        }
    }
}
