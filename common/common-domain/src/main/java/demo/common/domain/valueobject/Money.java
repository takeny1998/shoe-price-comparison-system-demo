package demo.common.domain.valueobject;

import java.math.BigDecimal;

public record Money(BigDecimal amount) {
    public Money {
        amount = amount.stripTrailingZeros();
    }
}
