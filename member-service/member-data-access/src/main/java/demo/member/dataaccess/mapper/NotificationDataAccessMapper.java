package demo.member.dataaccess.mapper;

import demo.member.dataaccess.entity.NotificationEntity;
import demo.member.domain.entity.Notification;

public final class NotificationDataAccessMapper {
    public NotificationEntity toEntity(final Notification notification) {
        return NotificationEntity.builder()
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

    public Notification toDomain(final NotificationEntity entity) {
        return Notification.builder()
                .id(entity.id())
                .memberId(entity.memberId())
                .profitId(entity.profitId())
                .status(entity.status())
                .minimumAtEvaluation(entity.minimum())
                .profit(entity.profit())
                .createdAt(entity.createdAt())
                .failures(entity.failures())
                .build();
    }
}
