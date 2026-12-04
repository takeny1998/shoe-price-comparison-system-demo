package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.Optional;

@Getter
@ToString
@EqualsAndHashCode
public class BaseIdentifier<T> {

    private final T value;

    protected BaseIdentifier(@NonNull T value) {
        this.value = value;
    }

    public static <T> @Nullable T findIdValue(final @Nullable BaseIdentifier<T> identifier) {
        return Optional.ofNullable(identifier)
                .map(BaseIdentifier::getValue)
                .orElse(null);
    }

}
