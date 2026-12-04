package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record GradeDiscount(
        @NonNull Integer gradeLevel,
        @NonNull Money discountAmount) {

    public boolean appliesTo(final @Nullable Integer actualGradeLevel) {
        return Objects.equals(gradeLevel, actualGradeLevel);
    }

    public Money applyDiscountTo(final @NonNull Money amount) {
        return amount.subtract(discountAmount);
    }
}
