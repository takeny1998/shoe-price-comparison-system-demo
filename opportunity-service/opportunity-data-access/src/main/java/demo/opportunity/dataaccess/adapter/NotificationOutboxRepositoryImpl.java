package demo.opportunity.dataaccess.adapter;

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
            transaction.state.notices().put(message.messageId(), message);
        }
    }

    @Override
    public List<NotificationOutboxMessage> pendingNotices() {
        synchronized (transaction) {
            return List.copyOf(transaction.state.notices().values());
        }
    }

    @Override
    public void markNoticePublished(final UUID messageId) {
        synchronized (transaction) {
            transaction.state.notices().remove(messageId);
        }
    }
}
