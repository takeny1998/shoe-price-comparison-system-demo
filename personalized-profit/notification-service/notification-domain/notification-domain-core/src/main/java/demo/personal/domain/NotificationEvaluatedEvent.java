package demo.personal.domain;

import java.time.Instant;
import lombok.Builder;

@Builder
public record NotificationEvaluatedEvent(Notification notification, Instant occurredAt) {}
