package demo.integration.domain.event;

import lombok.Builder;
import demo.integration.domain.entity.Integration;
import java.time.Instant;

public final class IntegrationCancelledEvent extends IntegrationEvent {
    @Builder
    public IntegrationCancelledEvent(final Integration integration, final Instant createdAt) {
        super(integration, createdAt);
    }
}
