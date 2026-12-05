package demo.integration.domain.service;

import demo.integration.domain.entity.Integration;
import demo.integration.domain.event.IntegrationApprovedEvent;
import demo.integration.domain.event.IntegrationCancelledEvent;
import demo.integration.domain.event.IntegrationCreatedEvent;

import java.util.List;

public interface IntegrationDomainService {
    IntegrationCreatedEvent createIntegration(Integration input);
    IntegrationApprovedEvent approveIntegration(Integration integration);
    Integration initCancellation(Integration integration, List<String> reasons);
    IntegrationCancelledEvent cancelIntegration(Integration integration, List<String> reasons);
}
