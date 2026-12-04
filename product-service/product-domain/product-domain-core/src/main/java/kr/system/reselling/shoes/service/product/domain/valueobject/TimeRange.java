package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.time.Instant;

public record TimeRange(@Nullable Instant start, @Nullable Instant end) {

    public boolean contains(final @NonNull Instant at) {
        return (start == null || !at.isBefore(start))
                && (end == null || !at.isAfter(end));
    }
}
