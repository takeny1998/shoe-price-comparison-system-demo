package demo.personal.application;

import demo.personal.domain.Member;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class QuoteRequests {
    private final Map<String, Opportunity> opportunitiesById = new HashMap<>();
    private final Set<QuoteRequest.Key> submitted = new HashSet<>();

    public void request(Opportunity opportunity, Iterable<Member> members, Consumer<QuoteRequest> submit) {
        var previous = opportunitiesById.putIfAbsent(opportunity.id(), opportunity);
        if (previous != null && !previous.equals(opportunity)) {
            throw new IllegalArgumentException("기존 기회의 가격 근거가 다릅니다.");
        }
        for (Member member : members) {
            if (!member.subscribed()) {
                continue;
            }
            var request = new QuoteRequest(opportunity, member.id(), member.discountWon());
            var key = request.key();
            if (submitted.contains(key)) {
                continue;
            }
            submit.accept(request);
            submitted.add(key);
        }
    }
}
