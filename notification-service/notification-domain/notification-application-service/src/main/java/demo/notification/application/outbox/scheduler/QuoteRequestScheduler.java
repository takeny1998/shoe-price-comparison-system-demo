package demo.notification.application.outbox.scheduler;

import demo.notification.application.ports.input.service.NotificationHandler;
import demo.notification.application.ports.input.service.NotificationHandler.CalculationResponse;
import demo.notification.application.ports.input.service.PendingQuotes;
import demo.notification.application.ports.input.service.PendingQuotes.Evaluation;
import demo.notification.application.ports.output.repository.QuoteRequestOutbox;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.valueobject.PurchaseOffer;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Component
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
