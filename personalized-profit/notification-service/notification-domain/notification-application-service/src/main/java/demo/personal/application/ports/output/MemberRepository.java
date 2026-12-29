package demo.personal.application.ports.output;

import demo.personal.domain.Member;
import demo.personal.domain.QuoteRequest.Key;
import demo.personal.domain.QuoteRequest;
import java.util.List;
import java.util.Optional;

public interface MemberRepository {
    record Subscriber(String memberId, long discountWon) {}

    record PendingQuote(QuoteRequest request, Member current) {}

    void save(Member member);
    List<Subscriber> findUnrequestedSubscribers(String opportunityId);
    Optional<PendingQuote> findForPendingQuote(Key key);
}
