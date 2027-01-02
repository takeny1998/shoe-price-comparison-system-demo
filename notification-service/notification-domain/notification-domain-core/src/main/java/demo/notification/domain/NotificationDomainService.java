package demo.notification.domain;

import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.valueobject.Quote;

public interface NotificationDomainService {
    default NotificationEvaluatedEvent evaluate(QuoteRequest request, Quote quote, Member member) {
        return evaluate(request.fixedPrices(), quote, member);
    }

    NotificationEvaluatedEvent evaluate(QuoteRequest.Basis basis, Quote quote, Member member);
}
