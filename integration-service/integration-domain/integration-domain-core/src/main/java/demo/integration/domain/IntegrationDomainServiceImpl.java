package demo.integration.domain;

import demo.integration.domain.entity.Integration;
import java.time.Clock;
import java.util.List;

public final class IntegrationDomainServiceImpl implements IntegrationDomainService {
    private final Clock clock;

    public IntegrationDomainServiceImpl(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public void createIntegration(final Integration integration) {
        integration.initialize(clock.instant());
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
