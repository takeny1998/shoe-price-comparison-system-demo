package demo.personal.application.outbox;

import demo.personal.application.ports.input.NotificationHandler;
import demo.personal.application.ports.input.NotificationHandler.CalculationResponse;
import demo.personal.application.ports.input.PendingQuotes;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import java.util.ArrayList;
import java.util.List;

public final class QuoteRequestScheduler implements PendingQuotes {
    private final QuoteRequestOutbox requests;
    private final NotificationHandler notifications;

    public QuoteRequestScheduler(QuoteRequestOutbox requests, NotificationHandler notifications) {
        this.requests = requests;
        this.notifications = notifications;
    }

    @Override
    public List<Evaluation> processPending() {
        var evaluations = new ArrayList<Evaluation>();
        for (var request : requests.pending()) {
            var response = new CalculationResponse(request.key(), request.calculate());
            notifications.evaluate(response).ifPresent(result -> evaluations.add(new Evaluation(request, result)));
        }
        return List.copyOf(evaluations);
    }
}
