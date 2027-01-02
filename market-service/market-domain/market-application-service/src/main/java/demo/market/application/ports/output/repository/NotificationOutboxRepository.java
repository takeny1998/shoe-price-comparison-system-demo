package demo.market.application.ports.output.repository;

import demo.market.application.outbox.model.notification.NotificationOutboxMessage;
import demo.outbox.OutboxStatus;

import java.util.List;
import java.util.UUID;

public interface NotificationOutboxRepository {
    void save(NotificationOutboxMessage message);

    List<NotificationOutboxMessage> findByOutboxStatus(OutboxStatus status);

    void updateStatus(UUID messageId, OutboxStatus status);
}
