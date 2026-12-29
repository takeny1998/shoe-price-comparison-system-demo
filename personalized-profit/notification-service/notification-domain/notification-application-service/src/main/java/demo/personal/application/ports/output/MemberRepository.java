package demo.personal.application.ports.output;

import demo.personal.domain.Member;
import demo.personal.domain.QuoteRequest.Key;
import java.util.List;
import java.util.Optional;

public interface MemberRepository {
    record Subscriber(String memberId, long discountWon) {}

    void save(Member member);
    List<Subscriber> findUnrequestedSubscribers(String opportunityId);
    Optional<Member> findForPendingQuote(Key key);
}
