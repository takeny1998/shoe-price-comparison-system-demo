package demo.product.domain.event;

import demo.product.domain.entity.Observation;
import java.time.Instant;

public final class ObservationCreatedEvent extends ObservationEvent {
    public ObservationCreatedEvent(final Observation observation, final Instant createdAt) {
        super(observation, createdAt);
    }
}
