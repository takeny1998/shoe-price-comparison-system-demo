package demo.common.domain.valueobject;

import lombok.experimental.Accessors;

import lombok.EqualsAndHashCode;

import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
@Accessors(fluent = true)
@EqualsAndHashCode
public final class Money {
    private final BigDecimal amount;

    public Money(final BigDecimal amount) {
        this.amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public Money subtract(final Money other) {
        return new Money(amount.subtract(other.amount()));
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }
}
