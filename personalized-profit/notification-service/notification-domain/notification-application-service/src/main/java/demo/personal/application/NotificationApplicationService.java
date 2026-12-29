package demo.personal.application;

import demo.personal.application.ports.input.NotificationHandler;
import demo.personal.application.ports.output.DeliveryOutbox;
import demo.personal.application.ports.output.MemberRepository;
import demo.personal.application.ports.output.NotificationRepository;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Notification;
import demo.personal.domain.NotificationDecision;
import demo.personal.domain.NotificationDomainException;
import demo.personal.domain.NotificationDomainService;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Validated
public class NotificationApplicationService implements NotificationHandler {
    private final MemberRepository members;
    private final NotificationDomainService domain;
    private final NotificationRepository notifications;
    private final QuoteRequestOutbox requests;
    private final DeliveryOutbox deliveries;

    public NotificationApplicationService(MemberRepository members, NotificationDomainService domain,
                                          NotificationRepository notifications, QuoteRequestOutbox requests,
                                          DeliveryOutbox deliveries) {
        this.members = members;
        this.domain = domain;
        this.notifications = notifications;
        this.requests = requests;
        this.deliveries = deliveries;
    }

    @Override
    @Transactional
    public Optional<Notification> evaluate(CalculationResponse response) {
        var key = response.requestKey();
        if (!key.equals(response.quote().key())) {
            throw new NotificationDomainException("견적 요청과 응답의 기회 또는 회원이 다릅니다.");
        }
        var previous = notifications.find(key);
        if (previous.isPresent()) {
            previous.get().requireSameResponse(response.quote());
            return previous;
        }
        var pending = members.findForPendingQuote(key);
        if (pending.isEmpty()) {
            return Optional.empty();
        }
        var evaluation = pending.get();
        var event = domain.evaluate(evaluation.request(), response.quote(), evaluation.current());
        notifications.save(event);
        if (event.notification().decision() == NotificationDecision.ELIGIBLE) {
            deliveries.enqueue(key);
        }
        requests.complete(key);
        return Optional.of(event.notification());
    }
}
