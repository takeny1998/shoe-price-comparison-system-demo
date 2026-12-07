package demo.member.dataaccess.adapter;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.output.repository.NotificationRepository;
import demo.member.dataaccess.adapter.MemberMemoryTransaction.NotificationKey;
import demo.member.dataaccess.mapper.NotificationDataAccessMapper;
import demo.member.domain.entity.Notification;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class NotificationRepositoryImpl implements NotificationRepository {
    private final MemberMemoryTransaction transaction;
    private final NotificationDataAccessMapper mapper = new NotificationDataAccessMapper();

    @Override
    public void save(final Notification notification) {
        synchronized (transaction) {
            transaction.state().notifications().put(new NotificationKey(notification.memberId(), notification.profitId()), mapper.toSnapshot(notification));
        }
    }

    @Override
    public Optional<Notification> findNotification(final MemberId memberId, final UUID profitId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().notifications().get(new NotificationKey(memberId, profitId)))
                    .map(mapper::toDomain);
        }
    }
}
