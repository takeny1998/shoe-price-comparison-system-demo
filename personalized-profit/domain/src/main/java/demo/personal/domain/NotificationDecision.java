package demo.personal.domain;

public enum NotificationDecision {
    QUOTE_REJECTED, UNSUBSCRIBED, NO_PROFIT, BELOW_MINIMUM, NO_DESTINATION, ELIGIBLE;

    public static NotificationDecision evaluate(Quote quote, Member current) {
        quote.requireMatchingMember(current);
        if (!(quote instanceof Quote.Calculated result)) {
            return QUOTE_REJECTED;
        }
        if (!current.subscribed()) {
            return UNSUBSCRIBED;
        }
        if (result.profitWon() <= 0) {
            return NO_PROFIT;
        }
        if (result.profitWon() < current.minimumProfitWon()) {
            return BELOW_MINIMUM;
        }
        return current.deliveryAvailable() ? ELIGIBLE : NO_DESTINATION;
    }
}
