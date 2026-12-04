package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.product.domain.valueobject.Benefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;

@Getter
@SuperBuilder
public class Promotion extends AggregateRoot<PromotionId> {

    private final String name;
    @lombok.Singular("condition")
    private final List<PromotionCondition> conditions;
    private final Benefit benefit;

    public boolean matches(
            final @Nullable Integer grade,
            final @Nullable PaymentMethod paymentMethod,
            final @NonNull Money amount,
            final @NonNull Instant evaluatedAt) {
        return conditions.stream().allMatch(condition -> condition.matches(
                grade, paymentMethod, amount, evaluatedAt));
    }
}
