package demo.notification.application;

import demo.notification.application.ports.input.service.NotificationHandler;
import demo.notification.application.ports.output.repository.DeliveryOutbox;
import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.application.ports.output.repository.MemberRepository.PendingQuote;
import demo.notification.application.ports.output.repository.NotificationRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutbox;
import demo.notification.domain.NotificationDomainService;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.exception.NotificationDomainException;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.domain.valueobject.Quote;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Optional;

@Validated
@Service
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
        Key key = response.requestKey();
        if (!key.equals(response.quote().key())) {
            throw new NotificationDomainException("견적 요청과 응답의 기회 또는 회원이 다릅니다.");
        }

        Optional<Notification> previous = notifications.find(key);
        if (previous.isPresent()) {
            previous.get().requireSameResponse(response.quote());
            return previous;
        }

        Optional<PendingQuote> pending = members.findForPendingQuote(key);
        if (pending.isEmpty()) {
            return Optional.empty();
        }

        PendingQuote evaluation = pending.get();
        return Optional.of(recordEvaluation(evaluation, evaluation.request().fixedPrices(), response.quote()));
    }

    @Override
    @Transactional
    public Optional<Notification> evaluateCurrent(Key key, PurchaseOffer offer) {
        return members.findForPendingQuote(key).map(pending -> {
            QuoteRequest.Basis priced = pending.request().pricedAt(offer);
            return recordEvaluation(pending, priced, priced.calculate());
        });
    }

    private Notification recordEvaluation(PendingQuote pending, QuoteRequest.Basis basis, Quote quote) {
        Key key = basis.key();
        NotificationEvaluatedEvent event = domain.evaluate(basis, quote, pending.current());
        notifications.save(event);
        if (event.notification().decision() == NotificationDecision.ELIGIBLE) {
            deliveries.enqueue(key);
        }

        requests.complete(key);
        return event.notification();
    }
}
