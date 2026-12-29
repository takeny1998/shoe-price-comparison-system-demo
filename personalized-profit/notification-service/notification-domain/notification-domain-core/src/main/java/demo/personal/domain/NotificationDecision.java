package demo.personal.domain;

public enum NotificationDecision {
    QUOTE_REJECTED, UNSUBSCRIBED, NO_PROFIT, BELOW_MINIMUM, NO_DESTINATION, ELIGIBLE;

    public static NotificationDecision evaluate(Quote quote, Member current) {
        quote.requireMatchingMember(current);
        return switch (quote) {
            case Quote.Rejected ignored -> QUOTE_REJECTED;
            case Quote.Calculated result -> result.decideFor(current);
        };
    }
}
