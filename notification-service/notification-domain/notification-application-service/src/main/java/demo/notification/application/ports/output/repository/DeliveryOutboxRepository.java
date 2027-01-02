package demo.notification.application.ports.output.repository;

import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote;

import java.util.List;

public interface DeliveryOutboxRepository {
    void enqueue(Key key);
    List<Quote.Calculated> pending();
    void complete(Key key);
}
