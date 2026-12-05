package demo.member.domain;

import java.util.OptionalInt;

public record MemberNotification(Rule rule, Decision decision, Delivery delivery, int attempt) {
    public enum Decision { WAITING_QUOTE, ELIGIBLE, BELOW_THRESHOLD, CALCULATION_FAILED, NOT_SUBSCRIBED }
    public enum Delivery { NONE, PENDING, FAILED, SENT }

    public record Rule(String memberId, boolean subscribed, int minimum, String quoteCondition) {}

    public static MemberNotification begin(Rule rule) {
        return new MemberNotification(rule, rule.subscribed ? Decision.WAITING_QUOTE : Decision.NOT_SUBSCRIBED,
                Delivery.NONE, 0);
    }

    public MemberNotification decide(OptionalInt quote) {
        if (decision != Decision.WAITING_QUOTE) {
            return this;
        }
        if (quote.isEmpty()) {
            return new MemberNotification(rule, Decision.CALCULATION_FAILED, Delivery.NONE, 0);
        }
        if (quote.getAsInt() <= 0 || quote.getAsInt() < rule.minimum) {
            return new MemberNotification(rule, Decision.BELOW_THRESHOLD, Delivery.NONE, 0);
        }
        return new MemberNotification(rule, Decision.ELIGIBLE, Delivery.PENDING, 1);
    }

    public MemberNotification finish(int attempted, boolean delivered) {
        if (delivery != Delivery.PENDING || attempt != attempted) {
            return this;
        }
        return new MemberNotification(rule, decision, delivered ? Delivery.SENT : Delivery.FAILED, attempt);
    }

    public MemberNotification retry() {
        if (delivery != Delivery.FAILED) {
            return this;
        }
        return new MemberNotification(rule, decision, Delivery.PENDING, attempt + 1);
    }
}
