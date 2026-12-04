package kr.system.reselling.shoes.service.integration.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
public class IntegrationCreatedEvent extends IntegrationEvent {

    @Builder
    public IntegrationCreatedEvent(@NonNull Integration integration, @NonNull Instant createdAt) {
        super(integration, createdAt);
    }

}
