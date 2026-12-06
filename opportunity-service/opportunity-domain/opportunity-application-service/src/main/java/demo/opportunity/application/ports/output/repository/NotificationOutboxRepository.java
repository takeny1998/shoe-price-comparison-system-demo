package demo.opportunity.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.opportunity.domain.entity.Profit;
import java.util.List;
import java.util.UUID;

public interface NotificationOutboxRepository {
    void saveNotice(NotificationOutboxMessage message);

    List<NotificationOutboxMessage> findNoticesByOutboxStatus(OutboxStatus status);

    void updateNoticeStatus(UUID messageId, OutboxStatus status);

    record NotificationOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, Profit profit) {}
}
