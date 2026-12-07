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
    private final NotificationDataAccessMapper mapper;

    @Override
    public void save(final Notification notification) {
        final NotificationKey key = new NotificationKey(notification.memberId(), notification.profitId());
        transaction.writableState().notifications().put(key, mapper.toSnapshot(notification));
    }

    @Override
    public Optional<Notification> findNotification(final MemberId memberId, final UUID profitId) {
        return Optional.ofNullable(transaction.state().notifications().get(new NotificationKey(memberId, profitId)))
                .map(mapper::toDomain);
    }
}
