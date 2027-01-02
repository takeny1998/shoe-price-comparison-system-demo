package demo.market.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.market.domain.entity.Comparison;
import java.time.Instant;
import java.util.List;

public abstract class ComparisonEvent extends DomainEvent<Comparison> {
    protected ComparisonEvent(final Comparison comparison, final Instant createdAt, final List<String> failures) {
        super(comparison, createdAt, failures);
    }

    public Comparison comparison() {
        return aggregateRoot();
    }
}
