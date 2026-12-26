package demo.personal.application;

import demo.personal.domain.Member;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public final class QuoteRequests {
    private final Map<QuoteRequest.Key, QuoteRequest> requested = new LinkedHashMap<>();

    public void request(Opportunity opportunity, Iterable<Member> members, Consumer<QuoteRequest> submit) {
        for (Member member : members) {
            if (!member.subscribed()) {
                continue;
            }
            var request = new QuoteRequest(opportunity, member.id(), member.discountWon());
            var previous = requested.get(request.key());
            if (previous != null) {
                if (!previous.opportunity().equals(opportunity)) {
                    throw new IllegalArgumentException("기존 기회의 가격 근거가 다릅니다.");
                }
                continue;
            }
            submit.accept(request);
            requested.put(request.key(), request);
        }
    }
}
