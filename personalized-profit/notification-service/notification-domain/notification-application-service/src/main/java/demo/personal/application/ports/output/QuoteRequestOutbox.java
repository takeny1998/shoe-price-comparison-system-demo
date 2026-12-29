package demo.personal.application.ports.output;

import demo.personal.domain.QuoteRequest;
import demo.personal.domain.QuoteRequest.Key;
import java.util.List;

public interface QuoteRequestOutbox {
    void enqueue(QuoteRequest request);
    List<QuoteRequest> pending();
    void complete(Key key);
}
