package demo.personal.application.ports.output;

import demo.personal.domain.Notification;
import demo.personal.domain.NotificationEvaluatedEvent;
import demo.personal.domain.QuoteRequest.Key;
import java.util.Optional;

public interface NotificationRepository {
    Optional<Notification> find(Key key);
    void save(NotificationEvaluatedEvent event);
}
