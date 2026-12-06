package demo.opportunity.application.outbox.scheduler.notification;

import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationOutboxHelper {
    private final NotificationOutboxRepository repository;

    public List<NotificationOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findNoticesByOutboxStatus(status);
    }

    public void updateOutboxMessage(final NotificationOutboxMessage message, final OutboxStatus status) {
        repository.updateNoticeStatus(message.messageId(), status);
    }
}
