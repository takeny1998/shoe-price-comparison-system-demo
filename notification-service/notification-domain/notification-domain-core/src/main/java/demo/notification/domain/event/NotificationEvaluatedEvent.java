package demo.notification.domain.event;

import demo.notification.domain.entity.Notification;

import lombok.Builder;

import java.time.Instant;

@Builder
public record NotificationEvaluatedEvent(Notification notification, Instant occurredAt) {}
