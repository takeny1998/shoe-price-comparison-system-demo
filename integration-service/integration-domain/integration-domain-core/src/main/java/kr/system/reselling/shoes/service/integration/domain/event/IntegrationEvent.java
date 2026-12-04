package kr.system.reselling.shoes.service.integration.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.domain.event.DomainEvent;

import java.time.Instant;

public abstract class IntegrationEvent extends DomainEvent<Integration> {

    protected IntegrationEvent(@NonNull Integration integration, @NonNull Instant createdAt) {
        super(integration, createdAt);
    }

    public @NonNull Integration getIntegration() {
        return super.getAggregateRoot();
    }
}
