package demo.personal.application.ports.output;

import demo.personal.domain.Quote;

public interface DeliveryPublisher {
    boolean send(Quote.Calculated quote);
}
