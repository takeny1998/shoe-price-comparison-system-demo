package demo.member.domain.event;

import demo.common.domain.valueobject.Money;
import demo.member.domain.entity.Notification;
import java.time.Instant;

public record NotificationCalculatedEvent(Notification notification, Money profit, Instant createdAt)
        implements NotificationEvent {}
