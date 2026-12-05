package demo.integration.application;

import demo.integration.application.ports.input.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import java.util.List;
import java.util.Objects;

public final class IntegrationContributionSaga {
    private final IntegrationRepository repository;
    private final IntegrationWorkflowStore store;
    private final IntegrationDataMapper mapper;

    public IntegrationContributionSaga(final IntegrationRepository repository, final IntegrationWorkflowStore store,
                                      final IntegrationDataMapper mapper) {
        this.repository = repository;
        this.store = store;
        this.mapper = mapper;
    }

    public void process(final ContributionResponse response) {
        final var current = store.findSaga(response.sagaId())
                .filter(saga -> saga.contribution() == SagaStatus.STARTED)
                .filter(saga -> saga.integrationId().equals(response.integrationId()));
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final var integration = repository.findById(saga.integrationId()).orElseThrow();
        integration.contribute();
        final var next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), response.contributionId(),
                SagaStatus.COMPLETED, SagaStatus.PROCESSING);
        store.commit(integration, next, List.of(mapper.toTransmission(next, mapper.toApproval(integration))));
    }

    public void rollback(final ContributionResponse response, final boolean compensation) {
        final SagaStatus expected = compensation ? SagaStatus.COMPENSATING : SagaStatus.STARTED;
        final var current = store.findSaga(response.sagaId())
                .filter(saga -> saga.contribution() == expected)
                .filter(saga -> saga.integrationId().equals(response.integrationId()))
                .filter(saga -> !compensation || Objects.equals(saga.contributionId(), response.contributionId()));
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final var integration = repository.findById(saga.integrationId()).orElseThrow();
        integration.cancel(response.failures());
        final var next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), response.contributionId(),
                SagaStatus.CANCELLED, compensation ? SagaStatus.CANCELLED : null);
        store.commit(integration, next, List.of());
    }
}
