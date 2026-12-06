package demo.product.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.product.domain.entity.Observation;
import java.time.Instant;

public abstract class ObservationEvent extends DomainEvent<Observation> {
    protected ObservationEvent(final Observation observation, final Instant createdAt) {
        super(observation, createdAt);
    }

    public Observation observation() {
        return aggregateRoot();
    }
}
