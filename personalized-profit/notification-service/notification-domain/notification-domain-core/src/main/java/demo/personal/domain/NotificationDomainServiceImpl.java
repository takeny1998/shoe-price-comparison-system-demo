package demo.personal.domain;

import java.time.Clock;

public final class NotificationDomainServiceImpl implements NotificationDomainService {
    private final Clock clock;

    public NotificationDomainServiceImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public NotificationEvaluatedEvent evaluate(QuoteRequest request, Quote quote, Member member) {
        if (quote instanceof Quote.Calculated result) {
            result.requireMatchingAmounts(request);
        }
        var decision = NotificationDecision.evaluate(quote, member);
        var notification = new Notification(quote, member.minimumProfitWon(), decision);
        return NotificationEvaluatedEvent.builder().notification(notification).occurredAt(clock.instant()).build();
    }
}
