package kr.system.reselling.shoes.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.domain.valueobject.PaymentPromotionId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

@Getter
@SuperBuilder
public class MarketPaymentPromotion extends BaseEntity<PaymentPromotionId> {

    private PaymentMethod paymentMethod;

    private Money discountAmount;

    private Money minAmount;

    private Boolean isApplicable;

    private Instant startDate;

    private Instant endDate;

    public boolean supports(final @Nullable PaymentMethod actualPaymentMethod) {
        return paymentMethod != null
                && paymentMethod.covers(actualPaymentMethod);
    }

    public boolean isApplicableTo(
            final @Nullable PaymentMethod actualPaymentMethod,
            final @NonNull Money cash,
            final @NonNull Instant evaluatedAt) {
        return Boolean.TRUE.equals(isApplicable)
                && supports(actualPaymentMethod)
                && satisfiesMinimumAmount(cash)
                && (startDate == null || !evaluatedAt.isBefore(startDate))
                && (endDate == null || !evaluatedAt.isAfter(endDate));
    }

    public Money applyDiscountTo(final @NonNull Money amount) {
        return amount.subtract(discountAmount);
    }

    private boolean satisfiesMinimumAmount(final @NonNull Money amount) {
        return minAmount == null
                || amount.isGreaterThanOrEqualTo(minAmount);
    }
}
