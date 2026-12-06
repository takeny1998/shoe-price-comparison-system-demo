package demo.integration.application;

import lombok.RequiredArgsConstructor;

import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import demo.integration.domain.IntegrationDomainService;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public final class IntegrationCreateHelper {
    private final IntegrationWorkflowStore store;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public void createIntegration(final CreationRequest request) {
        final var integration = mapper.toIntegration(request);
        domain.createIntegration(integration);
        final var saga = new Saga(UUID.randomUUID(), request.flowId(), integration.id(), null, SagaStatus.STARTED, null);
        store.commit(integration, saga, List.of(mapper.toTransmission(saga, mapper.toContribution(integration))));
    }
}
