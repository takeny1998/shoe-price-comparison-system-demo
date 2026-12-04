package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;

import java.time.Instant;

public record PaymentCondition(@NonNull PaymentMethod paymentMethod)
        implements PromotionCondition {

    @Override
    public boolean matches(
            final @Nullable Integer grade,
            final @Nullable PaymentMethod actual,
            final @NonNull Money amount,
            final @NonNull Instant evaluatedAt) {
        return paymentMethod.covers(actual);
    }
}
