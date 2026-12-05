package demo.integration.application;

import demo.integration.application.ports.input.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Cancellation;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Release;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import demo.integration.domain.IntegrationDomainService;
import java.util.List;
import java.util.Optional;

public final class IntegrationApprovalSaga {
    private final IntegrationRepository repository;
    private final IntegrationWorkflowStore store;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public IntegrationApprovalSaga(final IntegrationRepository repository, final IntegrationWorkflowStore store,
                                  final IntegrationDomainService domain, final IntegrationDataMapper mapper) {
        this.repository = repository;
        this.store = store;
        this.domain = domain;
        this.mapper = mapper;
    }

    public void process(final ApprovalResponse response) {
        final var current = pending(response, SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final var integration = repository.findById(saga.integrationId()).orElseThrow();
        domain.approveIntegration(integration);
        final var next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), saga.contributionId(),
                SagaStatus.COMPLETED, SagaStatus.COMPLETED);
        store.commit(integration, next, List.of(mapper.toTransmission(next, new Release(saga.integrationId()))));
    }

    public void rollback(final ApprovalResponse response, final boolean cancelled) {
        final var current = pending(response, cancelled ? SagaStatus.COMPENSATING : SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final var integration = repository.findById(saga.integrationId()).orElseThrow();
        if (cancelled) {
            integration.cancel(response.failures());
            store.commit(integration, new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), saga.contributionId(),
                    SagaStatus.CANCELLED, SagaStatus.CANCELLED), List.of());
            return;
        }
        domain.startIntegrationCancellation(integration, response.failures());
        final var next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), saga.contributionId(),
                SagaStatus.COMPENSATING, SagaStatus.COMPENSATING);
        store.commit(integration, next, List.of(mapper.toTransmission(next, new Cancellation(saga.integrationId()))));
    }

    private Optional<Saga> pending(final ApprovalResponse response, final SagaStatus status) {
        return store.findSaga(response.sagaId())
                .filter(saga -> saga.approval() == status && saga.integrationId().equals(response.integrationId()));
    }
}
