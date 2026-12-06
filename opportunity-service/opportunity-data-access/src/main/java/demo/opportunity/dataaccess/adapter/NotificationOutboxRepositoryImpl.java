package demo.opportunity.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository;
import demo.opportunity.application.ports.output.repository.NotificationOutboxRepository.NotificationOutboxMessage;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationOutboxRepositoryImpl implements NotificationOutboxRepository {
    private final OpportunityMemoryTransaction transaction;

    @Override
    public void saveNotice(final NotificationOutboxMessage message) {
        synchronized (transaction) {
            transaction.state.notices().save(message.messageId(), message);
        }
    }

    @Override
    public List<NotificationOutboxMessage> findNoticesByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state.notices().findByStatus(status);
        }
    }

    @Override
    public void updateNoticeStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state.notices().updateStatus(messageId, status);
        }
    }
}
