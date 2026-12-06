package demo.member.domain.event;

import demo.member.domain.entity.Notification;
import java.time.Instant;

public sealed interface NotificationEvent permits NotificationCalculatedEvent, NotificationFailedEvent {
    Notification notification();

    Instant createdAt();
}
