package kr.system.reselling.shoes.service.integration.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import lombok.Builder;

import java.time.Instant;

public class IntegrationApprovedEvent extends IntegrationEvent {

    @Builder
    public IntegrationApprovedEvent(final @NonNull Integration integration, final @NonNull Instant createdAt) {
        super(integration, createdAt);
    }
}
