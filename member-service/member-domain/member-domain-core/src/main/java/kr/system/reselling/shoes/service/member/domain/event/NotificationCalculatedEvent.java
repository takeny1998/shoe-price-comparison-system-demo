package kr.system.reselling.shoes.service.member.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.domain.valueobject.Money;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
public final class NotificationCalculatedEvent extends NotificationEvent {

    private final @NonNull Money profit;

    @Builder
    public NotificationCalculatedEvent(
            final @NonNull Notification notification,
            final @NonNull Money profit,
            final @NonNull Instant createdAt) {
        super(notification, createdAt);
        this.profit = profit;
    }
}
