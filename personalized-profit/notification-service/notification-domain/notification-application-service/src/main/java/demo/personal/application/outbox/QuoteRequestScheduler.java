package demo.personal.application.outbox;

import demo.personal.application.ports.input.NotificationHandler;
import demo.personal.application.ports.input.NotificationHandler.CalculationResponse;
import demo.personal.application.ports.input.PendingQuotes;
import demo.personal.application.ports.input.PendingQuotes.Evaluation;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Notification;
import demo.personal.domain.PurchaseOffer;
import demo.personal.domain.QuoteRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public final class QuoteRequestScheduler implements PendingQuotes {
    private final QuoteRequestOutbox requests;

    private final NotificationHandler notifications;

    public QuoteRequestScheduler(QuoteRequestOutbox requests, NotificationHandler notifications) {
        this.requests = requests;
        this.notifications = notifications;
    }

    @Override
    public List<Evaluation> processPending() {
        return evaluate(request -> notifications.evaluate(CalculationResponse.builder()
                .requestKey(request.key()).quote(request.calculate()).build()));
    }

    @Override
    public List<Evaluation> processPending(PurchaseOffer currentOffer) {
        return evaluate(request -> notifications.evaluateCurrent(request.key(), currentOffer));
    }

    private List<Evaluation> evaluate(Function<QuoteRequest, Optional<Notification>> judge) {
        List<Evaluation> evaluations = new ArrayList<>();
        for (QuoteRequest request : requests.pending()) {
            judge.apply(request).ifPresent(result -> evaluations.add(
                    Evaluation.builder().request(request).notification(result).build()));
        }
        return List.copyOf(evaluations);
    }
}
