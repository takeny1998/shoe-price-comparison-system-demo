package demo.common.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(BigDecimal amount) {
    public Money {
        Objects.requireNonNull(amount);
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public Money subtract(final Money other) {
        return new Money(amount.subtract(other.amount()));
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }
}
