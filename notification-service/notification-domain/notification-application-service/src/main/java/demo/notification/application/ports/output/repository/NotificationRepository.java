package demo.notification.application.ports.output.repository;

import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.event.NotificationEvaluatedEvent;

import java.util.Optional;

public interface NotificationRepository {
    Optional<Notification> find(Key key);
    void save(NotificationEvaluatedEvent event);
}
