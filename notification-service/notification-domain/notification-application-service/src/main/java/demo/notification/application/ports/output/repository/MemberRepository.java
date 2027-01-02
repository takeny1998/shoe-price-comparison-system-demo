package demo.notification.application.ports.output.repository;

import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;

import lombok.Builder;

import java.util.List;
import java.util.Optional;

public interface MemberRepository {
    @Builder
    record Subscriber(String memberId, long discountWon) {}

    @Builder
    record PendingQuote(QuoteRequest request, Member current) {}

    void save(Member member);
    List<Subscriber> findUnrequestedSubscribers(String opportunityId);
    Optional<PendingQuote> findForPendingQuote(Key key);
}
