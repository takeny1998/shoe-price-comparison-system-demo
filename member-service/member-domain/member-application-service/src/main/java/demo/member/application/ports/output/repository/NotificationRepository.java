package demo.member.application.ports.output.repository;

import demo.common.domain.valueobject.MemberId;
import demo.member.domain.entity.Notification;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {
    void save(Notification notification);

    Optional<Notification> findNotification(MemberId memberId, UUID profitId);
}
