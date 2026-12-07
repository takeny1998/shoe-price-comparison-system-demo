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
import lombok.Builder;

public final class NotificationDataAccessMapper {
    public NotificationSnapshot toSnapshot(final Notification notification) {
        return NotificationSnapshot.builder()
                .id(notification.notificationId())
                .memberId(notification.memberId())
                .profitId(notification.profitId())
                .status(notification.evaluatedStatus())
                .minimum(notification.minimumAtEvaluation())
                .profit(notification.profit())
                .createdAt(notification.createdAt())
                .failures(notification.failures())
                .build();
    }

    public Notification toDomain(final NotificationSnapshot snapshot) {
        return Notification.builder()
                .id(snapshot.id())
                .memberId(snapshot.memberId())
                .profitId(snapshot.profitId())
                .status(snapshot.status())
                .minimumAtEvaluation(snapshot.minimum())
                .profit(snapshot.profit())
                .createdAt(snapshot.createdAt())
                .failures(snapshot.failures())
                .build();
    }

    @Builder
    public record NotificationSnapshot(NotificationId id, MemberId memberId, UUID profitId, NotificationStatus status,
                                        Optional<Money> minimum, Optional<Money> profit, Instant createdAt, List<String> failures) {
        public NotificationSnapshot {
            failures = List.copyOf(failures);
        }
    }
}
