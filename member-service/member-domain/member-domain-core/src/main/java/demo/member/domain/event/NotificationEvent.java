package demo.member.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.member.domain.entity.Notification;
import java.time.Instant;

public abstract class NotificationEvent extends DomainEvent<Notification> {
    protected NotificationEvent(final Notification notification, final Instant createdAt) {
        super(notification, createdAt);
    }

    public Notification notification() {
        return aggregateRoot();
    }
}
