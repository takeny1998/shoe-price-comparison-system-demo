package demo.notification.domain.valueobject;

import demo.notification.domain.exception.NotificationDomainException;

import java.util.List;

/** 한 품목의 가상 구매 조건. 할인은 중복 적용하지 않는다. */
public record PurchaseOffer(long baseWon, List<Long> discounts) {
    public PurchaseOffer {
        discounts = List.copyOf(discounts);
        if (baseWon <= 0 || discounts.stream().anyMatch(amount -> amount <= 0 || amount >= baseWon)) {
            throw new NotificationDomainException("할인액은 0원보다 크고 기준가보다 작아야 합니다.");
        }
    }

    public long screeningPriceWon() {
        return baseWon - bestDiscountWithin(baseWon);
    }

    public long bestDiscountWithin(final long limitWon) {
        return discounts.stream().mapToLong(Long::longValue)
                .filter(amount -> amount <= limitWon).max().orElse(0L);
    }
}
