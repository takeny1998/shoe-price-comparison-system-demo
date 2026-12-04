package kr.system.reselling.shoes.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;
import java.util.List;

@ToString
public abstract class DomainEvent<T extends AggregateRoot<?>> {

    @Getter(AccessLevel.PROTECTED)
    private final T aggregateRoot;

    @Getter
    private final Instant createdAt;

    @Getter
    private final List<String> failureMessages;

    protected DomainEvent(final @NonNull T aggregateRoot, final @NonNull Instant createdAt) {
        this(aggregateRoot, createdAt, List.of());
    }

    protected DomainEvent(final @NonNull T aggregateRoot,
                          final @NonNull Instant createdAt,
                          final @NonNull List<String> failureMessages) {
        this.aggregateRoot = aggregateRoot;
        this.createdAt = createdAt;
        this.failureMessages = List.copyOf(failureMessages);
    }

}
