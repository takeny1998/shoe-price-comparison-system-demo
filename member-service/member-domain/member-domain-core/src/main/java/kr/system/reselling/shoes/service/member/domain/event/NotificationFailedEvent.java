package kr.system.reselling.shoes.service.member.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import lombok.Builder;

import java.time.Instant;

public final class NotificationFailedEvent extends NotificationEvent {

    @Builder
    public NotificationFailedEvent(
            final @NonNull Notification notification,
            final @NonNull Instant createdAt) {
        super(notification, createdAt);
    }
}
