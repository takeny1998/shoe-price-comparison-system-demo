package kr.system.reselling.shoes.service.member.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationId;

import java.util.Optional;

public interface NotificationRepository {
    @NonNull Optional<Notification> findById(@NonNull NotificationId notificationId);

    @NonNull Notification save(@NonNull Notification notification);
}
