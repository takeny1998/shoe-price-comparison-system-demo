package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.product.domain.entity.Resolution;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
public final class ResolutionChangedEvent extends DomainEvent<Resolution> {

    @Builder
    public ResolutionChangedEvent(
            final @NonNull Resolution resolution,
            final @NonNull Instant createdAt) {
        super(resolution, createdAt);
    }

    public Resolution getResolution() {
        return getAggregateRoot();
    }
}
