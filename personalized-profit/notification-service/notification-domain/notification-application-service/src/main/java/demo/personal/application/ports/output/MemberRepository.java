package demo.personal.application.ports.output;

import demo.personal.domain.Member;
import demo.personal.domain.QuoteRequest;
import demo.personal.domain.QuoteRequest.Key;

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
