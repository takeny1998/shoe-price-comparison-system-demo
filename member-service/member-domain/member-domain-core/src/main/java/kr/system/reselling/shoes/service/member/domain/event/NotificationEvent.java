package kr.system.reselling.shoes.service.member.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.member.domain.entity.Notification;

import java.time.Instant;

public abstract class NotificationEvent extends DomainEvent<Notification> {

    protected NotificationEvent(
            final @NonNull Notification notification,
            final @NonNull Instant createdAt) {
        super(notification, createdAt);
    }

    public @NonNull Notification getNotification() {
        return getAggregateRoot();
    }
}
