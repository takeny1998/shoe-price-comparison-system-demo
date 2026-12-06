package demo.member.domain.event;

import demo.common.domain.valueobject.Money;
import demo.member.domain.entity.Notification;
import java.time.Instant;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class NotificationCalculatedEvent extends NotificationEvent {
    private final Money profit;

    public NotificationCalculatedEvent(final Notification notification, final Money profit, final Instant createdAt) {
        super(notification, createdAt);
        this.profit = profit;
    }
}
