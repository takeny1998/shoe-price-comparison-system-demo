package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
public class ObservationCreatedEvent extends ObservationEvent {

    @Builder
    public ObservationCreatedEvent(
            final @NonNull Observation observation,
            final @NonNull Instant createdAt) {
        super(observation, createdAt);
    }
}
