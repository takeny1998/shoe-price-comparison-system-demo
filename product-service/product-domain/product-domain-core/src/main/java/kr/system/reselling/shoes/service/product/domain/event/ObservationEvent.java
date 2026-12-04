package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import lombok.Getter;

import java.time.Instant;

@Getter
public abstract class ObservationEvent extends DomainEvent<Observation> {

    protected ObservationEvent(
            final @NonNull Observation observation,
            final @NonNull Instant createdAt) {
        super(observation, createdAt);
    }

    public @NonNull Observation getObservation() {
        return getAggregateRoot();
    }
}
