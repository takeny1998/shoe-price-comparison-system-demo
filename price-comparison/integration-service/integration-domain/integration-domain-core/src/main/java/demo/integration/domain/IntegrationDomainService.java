package demo.integration.domain;

import demo.integration.domain.event.IntegrationApprovedEvent;
import demo.integration.domain.event.IntegrationCancelledEvent;
import demo.integration.domain.event.IntegrationCreatedEvent;
import demo.integration.domain.entity.Integration;
import java.util.List;

public interface IntegrationDomainService {
    IntegrationCreatedEvent createIntegration(Integration integration);

    IntegrationApprovedEvent approveIntegration(Integration integration);

    IntegrationCancelledEvent startIntegrationCancellation(Integration integration, List<String> failures);
}
