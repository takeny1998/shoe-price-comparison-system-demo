package demo.personal.domain;

import lombok.Builder;

@Builder
public record Notification(Quote quote, long minimumProfitWon, NotificationDecision decision) {
    public void requireSameResponse(Quote incoming) {
        if (!quote.equals(incoming)) {
            throw new NotificationDomainException("이미 평가한 견적과 다른 결과입니다.");
        }
    }
}
