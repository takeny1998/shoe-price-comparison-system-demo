package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record GradeEarning(
        @NonNull Integer gradeLevel,
        @NonNull Money earningAmount) {

    public boolean appliesTo(final @Nullable Integer actualGradeLevel) {
        return Objects.equals(gradeLevel, actualGradeLevel);
    }
}
