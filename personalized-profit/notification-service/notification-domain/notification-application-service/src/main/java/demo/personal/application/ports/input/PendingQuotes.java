package demo.personal.application.ports.input;

import demo.personal.domain.Notification;
import demo.personal.domain.QuoteRequest;
import java.util.List;

public interface PendingQuotes {
    record Evaluation(QuoteRequest request, Notification notification) {}

    List<Evaluation> processPending();
}
