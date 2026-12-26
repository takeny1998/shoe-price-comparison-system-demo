package demo.product.domain.event;

import lombok.Builder;
import demo.product.domain.entity.Observation;
import java.time.Instant;

public final class ObservationCreatedEvent extends ObservationEvent {
    @Builder
    public ObservationCreatedEvent(final Observation observation, final Instant createdAt) {
        super(observation, createdAt);
    }
}
