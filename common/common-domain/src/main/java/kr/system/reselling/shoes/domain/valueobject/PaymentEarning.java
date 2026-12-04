package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record PaymentEarning(
        @NonNull Integer gradeLevel,
        @NonNull PaymentMethod paymentMethod,
        @NonNull BigDecimal earningRate
) {
    public boolean appliesTo(
            final @Nullable Integer gradeLevel,
            final @Nullable PaymentMethod paymentMethod) {
        return Objects.equals(this.gradeLevel, gradeLevel)
                && this.paymentMethod.covers(paymentMethod);
    }

    public Money calculateEarningAmount(final @NonNull Money paymentAmount) {
        return new Money(paymentAmount.getAmount()
                .multiply(earningRate)
                .setScale(0, RoundingMode.FLOOR)
                .setScale(2));
    }
}
