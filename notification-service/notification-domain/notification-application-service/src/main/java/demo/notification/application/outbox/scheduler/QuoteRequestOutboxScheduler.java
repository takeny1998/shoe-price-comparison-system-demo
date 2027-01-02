package demo.notification.application.outbox.scheduler;

import demo.notification.application.ports.input.service.NotificationApplicationService;
import demo.notification.application.ports.input.service.NotificationApplicationService.CalculationResponse;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.valueobject.PurchaseOffer;

import lombok.Builder;
import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@RequiredArgsConstructor
@Component
public final class QuoteRequestOutboxScheduler {
    @Builder
    public record Evaluation(QuoteRequest request, Notification notification) {}

    private final QuoteRequestOutboxRepository requests;

    private final NotificationApplicationService notifications;

    public List<Evaluation> processPending() {
        return evaluate(request -> notifications.evaluate(CalculationResponse.builder()
                .requestKey(request.key()).quote(request.calculate()).build()));
    }

    public List<Evaluation> processPending(final PurchaseOffer currentOffer) {
        return evaluate(request -> notifications.evaluateCurrent(request.key(), currentOffer));
    }

    private List<Evaluation> evaluate(final Function<QuoteRequest, Optional<Notification>> judge) {
        final List<Evaluation> evaluations = new ArrayList<>();
        for (final QuoteRequest request : requests.pending()) {
            try {
                judge.apply(request).ifPresent(result -> evaluations.add(
                        Evaluation.builder().request(request).notification(result).build()));
            } catch (RuntimeException failure) {
                System.getLogger(QuoteRequestOutboxScheduler.class.getName()).log(
                        System.Logger.Level.WARNING, "계산이 실패한 회원의 요청만 대기 상태에 유지합니다.", failure);
            }
        }
        return List.copyOf(evaluations);
    }
}
