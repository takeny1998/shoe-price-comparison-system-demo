package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;

import java.time.Instant;

public interface PromotionCondition {

    boolean matches(
            @Nullable Integer grade,
            @Nullable PaymentMethod paymentMethod,
            @NonNull Money amount,
            @NonNull Instant evaluatedAt);
}
