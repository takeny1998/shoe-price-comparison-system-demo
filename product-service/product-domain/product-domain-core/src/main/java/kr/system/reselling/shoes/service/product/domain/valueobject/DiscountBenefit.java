package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.Money;

public record DiscountBenefit(@NonNull AmountRule amountRule) implements Benefit {

    @Override
    public @NonNull Money calculate(final @NonNull Money base) {
        return amountRule.calculate(base);
    }
}
