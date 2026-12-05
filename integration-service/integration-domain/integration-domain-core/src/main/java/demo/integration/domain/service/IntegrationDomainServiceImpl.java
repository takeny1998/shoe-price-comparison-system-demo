package demo.integration.domain.service;

import demo.integration.domain.entity.Integration;
import demo.integration.domain.event.IntegrationApprovedEvent;
import demo.integration.domain.event.IntegrationCancelledEvent;
import demo.integration.domain.event.IntegrationCreatedEvent;

import java.time.Clock;
import java.util.List;

public final class IntegrationDomainServiceImpl implements IntegrationDomainService {
    private final Clock clock;

    public IntegrationDomainServiceImpl(Clock clock) {
        this.clock = clock;
    }

    @Override
    public IntegrationCreatedEvent createIntegration(Integration input) {
        var at = clock.instant();
        return new IntegrationCreatedEvent(input.initialize(at), at);
    }

    @Override
    public IntegrationApprovedEvent approveIntegration(Integration integration) {
        return new IntegrationApprovedEvent(integration.approve(), clock.instant());
    }

    @Override
    public Integration initCancellation(Integration integration, List<String> reasons) {
        return integration.initCancellation(reasons);
    }

    @Override
    public IntegrationCancelledEvent cancelIntegration(Integration integration, List<String> reasons) {
        return new IntegrationCancelledEvent(integration.cancel(reasons), clock.instant());
    }
}
