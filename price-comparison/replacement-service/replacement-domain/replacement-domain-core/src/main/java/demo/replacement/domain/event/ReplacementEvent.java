package demo.replacement.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.replacement.domain.entity.Replacement;
import java.time.Instant;
import java.util.List;

public abstract class ReplacementEvent extends DomainEvent<Replacement> {
    protected ReplacementEvent(final Replacement replacement, final Instant createdAt) {
        super(replacement, createdAt);
    }

    protected ReplacementEvent(final Replacement replacement, final Instant createdAt, final List<String> failureMessages) {
        super(replacement, createdAt, failureMessages);
    }

    public Replacement replacement() {
        return aggregateRoot();
    }
}
