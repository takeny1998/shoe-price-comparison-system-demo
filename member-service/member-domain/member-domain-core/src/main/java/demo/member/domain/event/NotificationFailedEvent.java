package demo.member.domain.event;

import demo.member.domain.entity.Notification;
import java.time.Instant;

public record NotificationFailedEvent(Notification notification, Instant createdAt) implements NotificationEvent {}
