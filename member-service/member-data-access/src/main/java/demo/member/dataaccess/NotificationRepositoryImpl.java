package demo.member.dataaccess;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.output.repository.NotificationRepository;
import demo.member.domain.entity.Notification;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import demo.member.dataaccess.MemberMemoryTransaction.NotificationKey;
import demo.member.dataaccess.MemberMemoryTransaction.NotificationSnapshot;

@RequiredArgsConstructor
public final class NotificationRepositoryImpl implements NotificationRepository {
    private final MemberMemoryTransaction transaction;

    @Override
    public void save(final Notification notification) {
        synchronized (transaction) {
            final NotificationSnapshot snapshot = new NotificationSnapshot(notification.id(), notification.memberId(), notification.profitId(),
                    notification.status(), notification.minimumAtEvaluation(), notification.profit(),
                    notification.createdAt(), notification.failures());
            transaction.state.notifications().put(new NotificationKey(notification.memberId(), notification.profitId()), snapshot);
        }
    }

    @Override
    public Optional<Notification> findNotification(final MemberId memberId, final UUID profitId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state.notifications().get(new NotificationKey(memberId, profitId)))
                    .map(NotificationSnapshot::toDomain);
        }
    }
}
