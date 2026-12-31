package demo.common.domain.event;

import demo.common.domain.entity.AggregateRoot;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.time.Instant;
import java.util.List;

@Getter
@Accessors(fluent = true)
public abstract class DomainEvent<T extends AggregateRoot<?>> {
    @Getter(AccessLevel.PROTECTED)
    private final T aggregateRoot;

    private final Instant createdAt;

    private final List<String> failureMessages;

    protected DomainEvent(final T aggregateRoot, final Instant createdAt) {
        this(aggregateRoot, createdAt, List.of());
    }

    protected DomainEvent(final T aggregateRoot, final Instant createdAt, final List<String> failureMessages) {
        this.aggregateRoot = aggregateRoot;
        this.createdAt = createdAt;
        this.failureMessages = List.copyOf(failureMessages);
    }
}
