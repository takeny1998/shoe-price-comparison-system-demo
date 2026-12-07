package demo.integration.domain;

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
    public void approveIntegration(final Integration integration) {
        integration.approve();
    }

    @Override
    public void startIntegrationCancellation(final Integration integration, final List<String> failures) {
        integration.initCancellation(failures);
    }
}
