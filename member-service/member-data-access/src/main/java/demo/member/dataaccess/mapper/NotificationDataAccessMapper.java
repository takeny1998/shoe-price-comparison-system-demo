package demo.member.dataaccess.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.domain.entity.Notification;
import demo.member.domain.valueobject.NotificationId;
import demo.member.domain.valueobject.NotificationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class NotificationDataAccessMapper {
    public NotificationSnapshot toSnapshot(final Notification notification) {
        return new NotificationSnapshot(notification.id(), notification.memberId(), notification.profitId(),
                notification.status(), notification.minimumAtEvaluation(), notification.profit(),
                notification.createdAt(), notification.failures());
    }

    public Notification toDomain(final NotificationSnapshot snapshot) {
        return new Notification(snapshot.id(), snapshot.memberId(), snapshot.profitId(),
                snapshot.status(), snapshot.minimum(), snapshot.profit(), snapshot.createdAt(), snapshot.failures());
    }

    public record NotificationSnapshot(NotificationId id, MemberId memberId, UUID profitId, NotificationStatus status,
                                        Optional<Money> minimum, Optional<Money> profit, Instant createdAt, List<String> failures) {
        public NotificationSnapshot {
            failures = List.copyOf(failures);
        }
    }
}
