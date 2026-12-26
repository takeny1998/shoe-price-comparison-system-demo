package demo.integration.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.integration.domain.entity.Integration;
import java.time.Instant;

public abstract class IntegrationEvent extends DomainEvent<Integration> {
    protected IntegrationEvent(final Integration integration, final Instant createdAt) {
        super(integration, createdAt);
    }

    public Integration integration() {
        return aggregateRoot();
    }
}
