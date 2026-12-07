package demo.opportunity.dataaccess.adapter;

import demo.opportunity.application.outbox.model.notification.NotificationOutboxMessage;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.dataaccess.mapper.NotificationOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationOutboxRepositoryImpl implements NotificationOutboxRepository {
    private final OpportunityMemoryTransaction transaction;
    private final NotificationOutboxDataAccessMapper mapper = new NotificationOutboxDataAccessMapper();

    @Override
    public void saveNotice(final NotificationOutboxMessage message) {
        synchronized (transaction) {
            transaction.state().notices().save(message.messageId(), mapper.toSnapshot(message));
        }
    }

    @Override
    public List<NotificationOutboxMessage> findNoticesByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().notices().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(NotificationOutboxMessage.PROFITABILITY_NOTIFICATION_FLOW_NAME))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateNoticeStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().notices().updateStatus(messageId, status);
        }
    }
}
