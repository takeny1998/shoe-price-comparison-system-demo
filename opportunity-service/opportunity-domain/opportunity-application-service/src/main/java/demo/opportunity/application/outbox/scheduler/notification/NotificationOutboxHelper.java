package demo.opportunity.application.outbox.scheduler.notification;

import demo.opportunity.application.outbox.model.notification.NotificationEventPayload;
import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class NotificationOutboxHelper {
    private final NotificationOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<NotificationOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findNoticesByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxMessage(final NotificationOutboxMessage message, final OutboxStatus status) {
        repository.updateNoticeStatus(message.messageId(), status);
    }

    @Transactional
    public void saveNotificationOutboxMessage(final UUID flowId, final UUID sagaId, final NotificationEventPayload payload) {
        repository.saveNotice(new NotificationOutboxMessage(UUID.randomUUID(), flowId, sagaId, NotificationOutboxMessage.PROFITABILITY_NOTIFICATION_FLOW_NAME, payload));
    }
}
