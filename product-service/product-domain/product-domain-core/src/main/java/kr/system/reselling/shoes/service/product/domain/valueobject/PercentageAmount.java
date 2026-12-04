package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.Money;

import java.math.BigDecimal;

public record PercentageAmount(
        @NonNull BigDecimal rate,
        @Nullable Money maxAmount,
        @NonNull Money roundingUnit) implements AmountRule {

    @Override
    public @NonNull Money calculate(final @NonNull Money base) {
        final Money calculated = base
                .percentFloor(rate)
                .floor(roundingUnit.getAmount());
        return maxAmount == null
                ? calculated
                : Money.min(calculated, maxAmount);
    }
}
