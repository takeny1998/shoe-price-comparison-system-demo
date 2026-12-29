package demo.personal.domain;

public interface NotificationDomainService {
    NotificationEvaluatedEvent evaluate(QuoteRequest request, Quote quote, Member member);
}
