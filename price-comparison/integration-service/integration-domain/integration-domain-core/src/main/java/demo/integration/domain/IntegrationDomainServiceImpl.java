package demo.integration.domain;

import demo.integration.domain.event.IntegrationApprovedEvent;
import demo.integration.domain.event.IntegrationCancelledEvent;
import demo.integration.domain.event.IntegrationCreatedEvent;
import lombok.RequiredArgsConstructor;

import demo.integration.domain.entity.Integration;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public final class IntegrationDomainServiceImpl implements IntegrationDomainService {
    private final Clock clock;

    @Override
    public IntegrationCreatedEvent createIntegration(final Integration integration) {
        final Instant createdAt = clock.instant();
        integration.initialize(createdAt);
        return IntegrationCreatedEvent.builder()
                .integration(integration)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public IntegrationApprovedEvent approveIntegration(final Integration integration) {
        final Instant occurredAt = clock.instant();
        integration.approve();
        return IntegrationApprovedEvent.builder().integration(integration).createdAt(occurredAt).build();
    }

    @Override
    public IntegrationCancelledEvent startIntegrationCancellation(final Integration integration, final List<String> failures) {
        final Instant occurredAt = clock.instant();
        integration.initCancellation(failures);
        return IntegrationCancelledEvent.builder().integration(integration).createdAt(occurredAt).build();
    }
}
