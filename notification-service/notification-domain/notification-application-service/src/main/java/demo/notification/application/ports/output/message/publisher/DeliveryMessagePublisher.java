package demo.notification.application.ports.output.message.publisher;

import demo.notification.domain.valueobject.Quote;

public interface DeliveryMessagePublisher {
    boolean send(Quote.Calculated quote);
}
