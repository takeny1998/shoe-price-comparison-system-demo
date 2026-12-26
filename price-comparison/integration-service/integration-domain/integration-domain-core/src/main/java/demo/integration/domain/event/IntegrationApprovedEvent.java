package demo.integration.domain.event;

import lombok.Builder;
import demo.integration.domain.entity.Integration;
import java.time.Instant;

public final class IntegrationApprovedEvent extends IntegrationEvent {
    @Builder
    public IntegrationApprovedEvent(final Integration integration, final Instant createdAt) {
        super(integration, createdAt);
    }
}
