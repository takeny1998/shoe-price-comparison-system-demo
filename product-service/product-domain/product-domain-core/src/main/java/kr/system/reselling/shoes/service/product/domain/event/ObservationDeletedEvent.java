package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import lombok.Builder;

import java.time.Instant;

public class ObservationDeletedEvent extends ObservationEvent {

    @Builder
    public ObservationDeletedEvent(final @NonNull Observation product,
                               final @NonNull Instant createdAt) {
        super(product, createdAt);
    }
}
