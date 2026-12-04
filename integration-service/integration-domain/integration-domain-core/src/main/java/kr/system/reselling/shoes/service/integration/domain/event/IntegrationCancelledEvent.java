package kr.system.reselling.shoes.service.integration.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
public class IntegrationCancelledEvent extends IntegrationEvent {

    @Builder
    public IntegrationCancelledEvent(@NonNull Integration integration, @NonNull Instant createdAt) {
        super(integration, createdAt);
    }

}
