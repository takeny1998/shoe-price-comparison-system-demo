package demo.personal.domain;

public enum NotificationDecision {
    QUOTE_REJECTED, UNSUBSCRIBED, NO_PROFIT, BELOW_MINIMUM, NO_DESTINATION, ELIGIBLE;

    public static NotificationDecision evaluate(Quote quote, Member current) {
        if (!quote.key().memberId().equals(current.id())) {
            throw new IllegalArgumentException("견적을 요청한 회원과 평가 대상이 다릅니다.");
        }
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
