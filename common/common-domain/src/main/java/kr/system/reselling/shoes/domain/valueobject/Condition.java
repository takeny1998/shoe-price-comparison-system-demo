package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record Condition(
        @Nullable String gradeMarketCode,
        @Nullable Integer gradeLevel,
        @NonNull List<PaymentMethod> availablePaymentMethods,
        boolean includeEarningBenefits,
        boolean all) {

    public static final Condition ALL =
            new Condition(null, null, List.of(), true, true);

    public Condition(
            final @Nullable String gradeMarketCode,
            final @Nullable Integer gradeLevel,
            final @NonNull List<PaymentMethod> availablePaymentMethods,
            final boolean includeEarningBenefits) {
        this(gradeMarketCode, gradeLevel, availablePaymentMethods,
                includeEarningBenefits, false);
    }

    public Condition {
        availablePaymentMethods = List.copyOf(availablePaymentMethods);

        if (all && (gradeMarketCode != null
                || gradeLevel != null
                || !availablePaymentMethods.isEmpty()
                || !includeEarningBenefits)) {
            throw new IllegalArgumentException("Invalid ALL condition");
        }
    }

    public boolean isAll() {
        return all;
    }
}
