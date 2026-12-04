package kr.system.reselling.shoes.domain.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Getter
@EqualsAndHashCode
@NullMarked
public class Money {
    private final BigDecimal amount;

    public static final Money ZERO = new Money(new BigDecimal("0.00"));

    public Money(@NonNull BigDecimal amount) {
        if (amount == null) {
            throw new NullPointerException();
        }
        this.amount = amount;
    }

    public static boolean isLessOrEqualToZero(@Nullable Money money) {
        if (money == null) return false;
        return money.amount.compareTo(BigDecimal.ZERO) <= 0;
    }

    public static boolean isPositive(final @Nullable Money money) {
        return money != null
                && money.amount.compareTo(BigDecimal.ZERO) > 0;
    }

    public static @Nullable Money subtract(final @Nullable Money left, final @Nullable Money right) {
        if (left == null || right == null) return null;
        return left.subtract(right);
    }

    public static boolean isGreaterThan(final @Nullable Money left, final @Nullable Money right) {
        return left != null
                && right != null
                && left.amount.compareTo(right.amount) > 0;
    }

    public static @Nullable Money max(final @Nullable Money current, final @Nullable Money candidate) {
        if (current == null) return candidate;
        if (candidate == null) return current;
        return current.getAmount().compareTo(candidate.getAmount()) >= 0 ? current : candidate;
    }

    public static @Nullable Money min(final @Nullable Money current, final @Nullable Money candidate) {
        if (current == null) return candidate;
        if (candidate == null) return current;
        return current.getAmount().compareTo(candidate.getAmount()) <= 0 ? current : candidate;
    }

    public boolean isGreaterThan(@NonNull Money money) {
        return this.amount.compareTo(money.getAmount()) > 0;
    }

    public Money add(@NonNull Money money) {
        return new Money(setScale(this.amount.add(money.getAmount())));
    }

    public Money subtract(@NonNull Money money) {
        return new Money(setScale(this.amount.subtract(money.getAmount())));
    }

    public Money multiply(int multiplier) {
        return new Money(setScale(this.amount.multiply(new BigDecimal(multiplier))));
    }

    public Money percentFloor(final @NonNull BigDecimal percentageRate) {
        final BigDecimal floored = amount.multiply(percentageRate)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.FLOOR);
        return new Money(floored.setScale(2));
    }

    public Money floor(final @NonNull BigDecimal unit) {
        return new Money(amount.divide(unit, 0, RoundingMode.FLOOR)
                .multiply(unit).setScale(2));
    }

    public Money nonNegative() {
        if (amount.signum() < 0) {
            return ZERO;
        }
        return this;
    }

    public boolean isGreaterThanOrEqualTo(final @NonNull Money other) {
        return amount.compareTo(other.amount) >= 0;
    }

    public static @Nullable BigDecimal getNullableAmount(final @Nullable Money money) {
        if (money == null) return null;
        return money.amount;
    }

    private BigDecimal setScale(@NonNull BigDecimal input) {
        return input.setScale(2, RoundingMode.HALF_EVEN);
    }
}
