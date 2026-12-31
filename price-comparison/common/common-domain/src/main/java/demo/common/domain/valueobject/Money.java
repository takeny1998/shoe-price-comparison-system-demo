package demo.common.domain.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
@Accessors(fluent = true)
@EqualsAndHashCode
public final class Money {
    private final BigDecimal amount;

    public Money(final BigDecimal amount) {
        this.amount = normalize(amount);
    }

    public static BigDecimal normalize(final BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public Money subtract(final Money other) {
        return new Money(amount.subtract(other.amount()));
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }
}
