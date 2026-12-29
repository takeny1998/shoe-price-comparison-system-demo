package demo.personal.domain;

public sealed interface Quote {
    QuoteRequest.Key key();

    default void requireMatchingMember(Member member) {
        if (!key().memberId().equals(member.id())) {
            throw new NotificationDomainException("견적을 요청한 회원과 평가 대상이 다릅니다.");
        }
    }

    record Calculated(QuoteRequest.Key key, long netCostWon, long profitWon) implements Quote {
        NotificationDecision decideFor(Member current) {
            if (!current.subscribed()) {
                return NotificationDecision.UNSUBSCRIBED;
            }
            if (profitWon <= 0) {
                return NotificationDecision.NO_PROFIT;
            }
            if (profitWon < current.minimumProfitWon()) {
                return NotificationDecision.BELOW_MINIMUM;
            }
            return current.deliveryAvailable() ? NotificationDecision.ELIGIBLE : NotificationDecision.NO_DESTINATION;
        }
    }

    record Rejected(QuoteRequest.Key key, String reason) implements Quote {}
}
