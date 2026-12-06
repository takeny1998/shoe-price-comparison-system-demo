package demo.member.domain.event;

import demo.common.domain.Money;
import demo.member.domain.Notification;
import java.time.Instant;

public record NotificationCalculatedEvent(Notification notification, Money profit, Instant createdAt)
        implements NotificationEvent {}
