package demo.personal.domain;

import java.time.Clock;

public final class NotificationDomainServiceImpl implements NotificationDomainService {
    private final Clock clock;

    public NotificationDomainServiceImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public NotificationEvaluatedEvent evaluate(QuoteRequest.Basis basis, Quote quote, Member member) {
        validateRequest(basis, quote, member);

        NotificationDecision decision = quote.decideFor(basis, member);
        Notification notification =
                Notification.builder()
                        .quote(quote)
                        .minimumProfitWon(member.minimumProfitWon())
                        .decision(decision)
                        .build();

        return NotificationEvaluatedEvent.builder().notification(notification).occurredAt(clock.instant()).build();
    }

    private void validateRequest(QuoteRequest.Basis basis, Quote quote, Member member) {
        if (!basis.key().equals(quote.key())) {
            throw new NotificationDomainException("최초 요청과 견적의 기회 또는 회원이 다릅니다.");
        }

        if (!basis.key().memberId().equals(member.id())) {
            throw new NotificationDomainException("견적을 요청한 회원과 평가 대상이 다릅니다.");
        }
    }
}
