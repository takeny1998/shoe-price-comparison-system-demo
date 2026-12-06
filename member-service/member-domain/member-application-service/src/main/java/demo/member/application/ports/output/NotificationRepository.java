package demo.member.application.ports.output;

import demo.common.domain.MemberId;
import demo.member.domain.Notification;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository {
    void save(Notification notification);

    Optional<Notification> findNotification(MemberId memberId, UUID profitId);
}
