package demo.personal.application;

import demo.personal.domain.Member;
import demo.personal.domain.NotificationDecision;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest.Key;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Notifications {
    public record Evaluation(Quote quote, long minimumProfitWon, NotificationDecision decision) {}

    @FunctionalInterface
    public interface Delivery {
        boolean send(Quote.Calculated result);
    }

    private final Map<Key, Evaluation> evaluations = new HashMap<>();
    private final Map<Key, Quote.Calculated> pending = new LinkedHashMap<>();

    public Evaluation evaluate(Quote quote, Member current) {
        var previous = evaluations.get(quote.key());
        if (previous != null) {
            quote.requireMatchingMember(current);
            if (!previous.quote().equals(quote)) {
                throw new IllegalArgumentException("이미 평가한 견적과 다른 결과입니다.");
            }
            return previous;
        }
        var decision = NotificationDecision.evaluate(quote, current);
        var result = new Evaluation(quote, current.minimumProfitWon(), decision);
        evaluations.put(quote.key(), result);
        if (decision == NotificationDecision.ELIGIBLE) {
            pending.put(quote.key(), (Quote.Calculated) quote);
        }
        return result;
    }

    public List<Key> deliverPending(Delivery delivery) {
        var delivered = new ArrayList<Key>();
        var remaining = pending.entrySet().iterator();
        while (remaining.hasNext()) {
            var entry = remaining.next();
            boolean sent;
            try {
                sent = delivery.send(entry.getValue());
            } catch (RuntimeException failure) {
                System.getLogger(Notifications.class.getName()).log(
                        System.Logger.Level.WARNING, "알림을 전송하지 못해 재시도 대상으로 유지합니다.", failure);
                continue;
            }
            if (sent) {
                delivered.add(entry.getKey());
                remaining.remove();
            }
        }
        return List.copyOf(delivered);
    }
}
