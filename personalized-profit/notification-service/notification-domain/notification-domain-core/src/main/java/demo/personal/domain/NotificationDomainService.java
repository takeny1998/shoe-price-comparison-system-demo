package demo.personal.domain;

public interface NotificationDomainService {
    default NotificationEvaluatedEvent evaluate(QuoteRequest request, Quote quote, Member member) {
        return evaluate(request.fixedPrices(), quote, member);
    }

    NotificationEvaluatedEvent evaluate(QuoteRequest.Basis basis, Quote quote, Member member);
}
