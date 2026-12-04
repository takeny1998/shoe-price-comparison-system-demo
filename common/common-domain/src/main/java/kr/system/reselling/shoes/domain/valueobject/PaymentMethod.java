package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

public record PaymentMethod(
        @NonNull String categoryName,
        @Nullable String providerName) {

    public boolean covers(final @Nullable PaymentMethod actual) {
        if (actual == null) {
            return false;
        }

        return Objects.equals(categoryName, actual.categoryName)
                && (providerName == null
                        || Objects.equals(providerName, actual.providerName));
    }

    public boolean isCompatibleWith(final @NonNull PaymentMethod other) {
        return Objects.equals(categoryName, other.categoryName)
                && (providerName == null
                        || other.providerName == null
                        || Objects.equals(providerName, other.providerName));
    }

    public Optional<PaymentMethod> intersection(final @NonNull PaymentMethod other) {
        if (!isCompatibleWith(other)) {
            return Optional.empty();
        }

        return Optional.of(new PaymentMethod(
                categoryName,
                providerName != null ? providerName : other.providerName()));
    }
}
