package demo.personal.application.ports.output;

import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest.Key;
import java.util.List;

public interface DeliveryOutbox {
    void enqueue(Key key);
    List<Quote.Calculated> pending();
    void complete(Key key);
}
