package demo.notification.application.ports.output.repository;

import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;

import java.util.List;

public interface QuoteRequestOutboxRepository {
    void enqueue(QuoteRequest request);
    List<QuoteRequest> pending();
    void complete(Key key);
}
