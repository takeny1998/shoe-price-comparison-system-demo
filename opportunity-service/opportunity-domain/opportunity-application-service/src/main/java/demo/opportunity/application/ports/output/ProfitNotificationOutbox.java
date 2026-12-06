package demo.opportunity.application.ports.output;

import demo.opportunity.domain.entity.Profit;
import java.util.List;
import java.util.UUID;

public interface ProfitNotificationOutbox {
    void saveNotice(NotificationOutboxMessage message);

    List<NotificationOutboxMessage> pendingNotices();

    void markNoticePublished(UUID messageId);

    record NotificationOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, Profit profit) {}
}
