package demo.member.application;

import demo.member.domain.MemberNotification;
import demo.member.domain.MemberNotification.Decision;
import demo.member.domain.MemberNotification.Delivery;
import demo.member.domain.MemberNotification.Rule;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.UnaryOperator;

public final class MemberService {
    public record Candidate(String id) {}
    public record Key(String candidateId, String memberId) {}

    public sealed interface Task permits QuoteRequest, DeliveryIntent {}
    public record QuoteRequest(Key key, String condition) implements Task {}
    public record DeliveryIntent(Key key, int attempt) implements Task {}

    public interface Store {
        List<Rule> members();
        Optional<MemberNotification> find(Key key);
        void commit(Key key, MemberNotification notification, Optional<Task> task);
    }

    private final Store store;

    public MemberService(Store store) {
        this.store = store;
    }

    public void onCandidate(Candidate candidate) {
        for (var rule : store.members()) {
            var key = new Key(candidate.id(), rule.memberId());
            if (store.find(key).isEmpty()) {
                var notification = MemberNotification.begin(rule);
                store.commit(key, notification, notification.decision() == Decision.WAITING_QUOTE
                        ? Optional.of(new QuoteRequest(key, rule.quoteCondition())) : Optional.empty());
            }
        }
    }

    public void onQuote(Key key, OptionalInt quote) {
        change(key, notification -> notification.decide(quote));
    }

    public void onDelivery(Key key, int attempt, boolean delivered) {
        change(key, notification -> notification.finish(attempt, delivered));
    }

    public void retry(Key key) {
        change(key, MemberNotification::retry);
    }

    private void change(Key key, UnaryOperator<MemberNotification> transition) {
        store.find(key).ifPresent(before -> {
            var after = transition.apply(before);
            if (after != before) {
                store.commit(key, after, after.delivery() == Delivery.PENDING
                        ? Optional.of(new DeliveryIntent(key, after.attempt())) : Optional.empty());
            }
        });
    }
}
