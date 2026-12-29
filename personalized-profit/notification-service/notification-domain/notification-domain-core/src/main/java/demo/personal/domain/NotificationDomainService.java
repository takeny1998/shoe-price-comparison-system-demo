package demo.personal.domain;

import java.time.Clock;

public final class NotificationDomainService {
    private final Clock clock;

    public NotificationDomainService(Clock clock) {
        this.clock = clock;
    }

    public NotificationEvaluatedEvent evaluate(Quote quote, Member member) {
        var decision = NotificationDecision.evaluate(quote, member);
        var notification = new Notification(quote, member.minimumProfitWon(), decision);
        return new NotificationEvaluatedEvent(notification, clock.instant());
    }
}
