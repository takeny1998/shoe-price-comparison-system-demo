package demo.integration.domain;

import lombok.RequiredArgsConstructor;

import demo.integration.domain.entity.Integration;
import java.time.Clock;
import java.util.List;

@RequiredArgsConstructor
public final class IntegrationDomainServiceImpl implements IntegrationDomainService {
    private final Clock clock;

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
