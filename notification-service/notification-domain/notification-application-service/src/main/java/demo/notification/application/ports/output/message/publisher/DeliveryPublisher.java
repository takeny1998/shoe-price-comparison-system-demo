package demo.notification.application.ports.output.message.publisher;

import demo.notification.domain.valueobject.Quote;

public interface DeliveryPublisher {
    boolean send(Quote.Calculated quote);
}
