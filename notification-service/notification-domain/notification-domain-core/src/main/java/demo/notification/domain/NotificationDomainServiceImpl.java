package demo.notification.domain;

import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.event.NotificationEvaluatedEvent;
import demo.notification.domain.exception.NotificationDomainException;
import demo.notification.domain.valueobject.NotificationDecision;
import demo.notification.domain.valueobject.Quote;

import java.time.Clock;

public final class NotificationDomainServiceImpl implements NotificationDomainService {
    private final Clock clock;

    public NotificationDomainServiceImpl(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public NotificationEvaluatedEvent evaluate(final QuoteRequest.Basis basis, final Quote quote, final Member member) {
        validateRequest(basis, quote, member);

        final NotificationDecision decision = quote.decideFor(basis, member);
        final Notification notification =
                Notification.builder()
                        .quote(quote)
                        .minimumProfitWon(member.minimumProfitWon())
                        .decision(decision)
                        .build();

        return NotificationEvaluatedEvent.builder().notification(notification).occurredAt(clock.instant()).build();
    }

    private void validateRequest(final QuoteRequest.Basis basis, final Quote quote, final Member member) {
        if (!basis.key().equals(quote.key())) {
            throw new NotificationDomainException("최초 요청과 견적의 기회 또는 회원이 다릅니다.");
        }

        if (!basis.key().memberId().equals(member.id())) {
            throw new NotificationDomainException("견적을 요청한 회원과 평가 대상이 다릅니다.");
        }
    }
}
