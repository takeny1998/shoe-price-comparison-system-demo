package demo.integration.application;

import java.util.Optional;
import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import demo.integration.domain.IntegrationDomainService;
import demo.integration.domain.entity.Integration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationCreateHelper {
    private final IntegrationWorkflowStore store;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public void createIntegration(final CreationRequest request) {
        final Integration integration = domain.createIntegration(request.productId(), request.observationId(), request.revision(),
                request.market(), request.tradeType(), request.entryId(), request.price(), request.observedAt(), request.validUntil());
        final Saga saga = new Saga(UUID.randomUUID(), request.flowId(), integration.id(), Optional.empty(), SagaStatus.STARTED, Optional.empty());
        store.commit(integration, saga, List.of(mapper.toTransmission(saga, mapper.toContribution(integration))));
    }
}
