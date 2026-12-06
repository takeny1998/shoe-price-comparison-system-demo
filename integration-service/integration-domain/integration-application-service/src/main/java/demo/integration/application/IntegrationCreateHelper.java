package demo.integration.application;

import java.util.Optional;
import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationCreationOutbox;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ContributionSaga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import demo.integration.domain.IntegrationDomainService;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.event.IntegrationCreatedEvent;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationCreateHelper {
    private final IntegrationCreationOutbox store;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public void createIntegration(final CreationRequest request) {
        final IntegrationCreatedEvent event = domain.createIntegration(mapper.toIntegration(request));
        final Integration integration = event.integration();
        final ContributionSaga saga = new ContributionSaga(UUID.randomUUID(), request.flowId(), integration.id(),
                Optional.empty(), SagaStatus.STARTED);
        store.commitCreation(integration, saga, mapper.toTransmission(saga.sagaId(), saga.flowId(), mapper.toContribution(event)),
                mapper.toCreationResponse(request.flowId(), event));
    }
}
