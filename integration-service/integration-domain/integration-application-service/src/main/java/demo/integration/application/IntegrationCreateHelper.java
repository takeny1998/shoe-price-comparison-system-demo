package demo.integration.application;

import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import demo.integration.domain.IntegrationDomainService;
import java.util.List;
import java.util.UUID;

public final class IntegrationCreateHelper {
    private final IntegrationWorkflowStore store;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public IntegrationCreateHelper(final IntegrationWorkflowStore store, final IntegrationDomainService domain,
                                   final IntegrationDataMapper mapper) {
        this.store = store;
        this.domain = domain;
        this.mapper = mapper;
    }

    public void createIntegration(final CreationRequest request) {
        if (!request.price().isPositive()) {
            throw new IllegalArgumentException("통합 회차의 관측 가격은 양수여야 합니다.");
        }
        final var integration = mapper.toIntegration(request);
        domain.createIntegration(integration);
        final var saga = new Saga(UUID.randomUUID(), request.flowId(), integration.id(), null, SagaStatus.STARTED, null);
        store.commit(integration, saga, List.of(mapper.toTransmission(saga, mapper.toContribution(integration))));
    }
}
