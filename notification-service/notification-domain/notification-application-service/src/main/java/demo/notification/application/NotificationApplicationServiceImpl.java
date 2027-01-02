package demo.notification.application;

import demo.notification.application.ports.input.service.NotificationApplicationService;
import demo.notification.application.ports.output.repository.DeliveryOutboxRepository;
import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.application.ports.output.repository.MemberRepository.PendingQuote;
import demo.notification.application.ports.output.repository.NotificationRepository;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.NotificationDomainService;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.exception.NotificationDomainException;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.domain.valueobject.Quote;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Optional;

@Validated
@RequiredArgsConstructor
@Service
public class NotificationApplicationServiceImpl implements NotificationApplicationService {
    private final MemberRepository members;

    private final NotificationDomainService domain;

    private final NotificationRepository notifications;

    private final QuoteRequestOutboxRepository requests;

    private final DeliveryOutboxRepository deliveries;

    @Override
    @Transactional
    public Optional<Notification> evaluate(final CalculationResponse response) {
        final Key key = response.requestKey();
        if (!key.equals(response.quote().key())) {
            throw new NotificationDomainException("견적 요청과 응답의 기회 또는 회원이 다릅니다.");
        }

        final Optional<Notification> previous = notifications.find(key);
        if (previous.isPresent()) {
            previous.get().requireSameResponse(response.quote());
            return previous;
        }

        final Optional<PendingQuote> pending = members.findForPendingQuote(key);
        if (pending.isEmpty()) {
            return Optional.empty();
        }

        final PendingQuote evaluation = pending.get();
        return Optional.of(recordEvaluation(evaluation, evaluation.request().fixedPrices(), response.quote()));
    }

    @Override
    @Transactional
    public Optional<Notification> evaluateCurrent(final Key key, final PurchaseOffer offer) {
        return members.findForPendingQuote(key).map(pending -> {
            final QuoteRequest.Basis priced = pending.request().pricedAt(offer);
            return recordEvaluation(pending, priced, priced.calculate());
        });
    }

    private Notification recordEvaluation(
            final PendingQuote pending, final QuoteRequest.Basis basis, final Quote quote) {
        final Key key = basis.key();
        final NotificationEvaluatedEvent event = domain.evaluate(basis, quote, pending.current());
        notifications.save(event);
        if (event.notification().decision() == NotificationDecision.ELIGIBLE) {
            deliveries.enqueue(key);
        }

        requests.complete(key);
        return event.notification();
    }
}
