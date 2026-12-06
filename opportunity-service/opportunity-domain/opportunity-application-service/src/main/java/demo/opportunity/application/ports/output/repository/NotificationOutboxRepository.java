package demo.opportunity.application.ports.output.repository;

import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;

public interface NotificationOutboxRepository {
    void saveNotice(NotificationOutboxMessage message);

    List<NotificationOutboxMessage> findNoticesByOutboxStatus(OutboxStatus status);

    void updateNoticeStatus(UUID messageId, OutboxStatus status);
}
