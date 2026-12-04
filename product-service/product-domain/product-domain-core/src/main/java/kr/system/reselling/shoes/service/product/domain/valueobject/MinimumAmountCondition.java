package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;

import java.time.Instant;

public record MinimumAmountCondition(@NonNull Money minimumAmount)
        implements PromotionCondition {

    @Override
    public boolean matches(
            final @Nullable Integer grade,
            final @Nullable PaymentMethod paymentMethod,
            final @NonNull Money amount,
            final @NonNull Instant evaluatedAt) {
        return amount.isGreaterThanOrEqualTo(minimumAmount);
    }
}
