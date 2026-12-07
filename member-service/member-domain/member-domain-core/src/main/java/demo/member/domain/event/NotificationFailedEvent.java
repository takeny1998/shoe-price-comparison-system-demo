package demo.member.domain.event;

import lombok.Builder;
import demo.member.domain.entity.Notification;
import java.time.Instant;

public final class NotificationFailedEvent extends NotificationEvent {
    @Builder
    public NotificationFailedEvent(final Notification notification, final Instant createdAt) {
        super(notification, createdAt);
    }
}
