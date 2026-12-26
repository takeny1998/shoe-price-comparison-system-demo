package demo.replacement.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.replacement.domain.entity.Replacement;
import java.time.Instant;

public abstract class ReplacementEvent extends DomainEvent<Replacement> {
    protected ReplacementEvent(final Replacement replacement, final Instant createdAt) {
        super(replacement, createdAt);
    }

    public Replacement replacement() {
        return aggregateRoot();
    }
}
