package demo.notification.domain.entity;

import demo.notification.domain.exception.NotificationDomainException;

import lombok.Builder;

@Builder
public record Opportunity(String id, long buyingWon, long sellingWon) {
    public void requireSamePrices(final Opportunity incoming) {
        if (!equals(incoming)) {
            throw new NotificationDomainException("기존 기회의 가격 근거가 다릅니다.");
        }
    }

    public boolean hasPositiveSpread() {
        return sellingWon > buyingWon;
    }

    public long spreadWon() {
        return sellingWon - buyingWon;
    }
}
