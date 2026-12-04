package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.Money;

public record FixedAmount(@NonNull Money amount) implements AmountRule {

    @Override
    public @NonNull Money calculate(final @NonNull Money base) {
        return amount;
    }
}
