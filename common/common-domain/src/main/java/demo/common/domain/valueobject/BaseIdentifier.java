package demo.common.domain.valueobject;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.jspecify.annotations.Nullable;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class BaseIdentifier<T> {
    private final T value;

    @Override
    public final boolean equals(final @Nullable Object other) {
        return other instanceof BaseIdentifier<?> identifier
                && getClass() == identifier.getClass() && value.equals(identifier.value);
    }

    @Override
    public final int hashCode() {
        return value.hashCode();
    }

    @Override
    public final String toString() {
        return getClass().getSimpleName() + "[value=" + value + "]";
    }
}
