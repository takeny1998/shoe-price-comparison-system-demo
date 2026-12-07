package demo.integration.domain;

import demo.integration.domain.event.IntegrationCreatedEvent;
import demo.integration.domain.entity.Integration;
import java.util.List;

public interface IntegrationDomainService {
    IntegrationCreatedEvent createIntegration(Integration integration);

    void approveIntegration(Integration integration);

    void startIntegrationCancellation(Integration integration, List<String> failures);
}
