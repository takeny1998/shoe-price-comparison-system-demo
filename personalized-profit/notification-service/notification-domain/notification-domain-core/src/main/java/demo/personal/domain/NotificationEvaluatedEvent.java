package demo.personal.domain;

import java.time.Instant;

public record NotificationEvaluatedEvent(Notification notification, Instant occurredAt) {}
