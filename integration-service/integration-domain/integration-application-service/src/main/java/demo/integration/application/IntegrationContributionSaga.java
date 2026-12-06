package demo.integration.application;

import demo.integration.domain.exception.IntegrationNotFoundException;
import demo.integration.application.ports.input.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import demo.integration.domain.entity.Integration;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionSaga {
    private final IntegrationRepository repository;
    private final IntegrationWorkflowStore store;
    private final IntegrationDataMapper mapper;

    public void process(final ContributionResponse response) {
        final Optional<Saga> current = store.findSaga(response.sagaId())
                .filter(saga -> saga.contribution() == SagaStatus.STARTED)
                .filter(saga -> saga.integrationId().equals(response.integrationId()));
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        integration.contribute();
        final Saga next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), Optional.of(response.contributionId()),
                SagaStatus.COMPLETED, Optional.of(SagaStatus.PROCESSING));
        store.commit(integration, next, List.of(mapper.toTransmission(next, mapper.toApproval(integration))));
    }

    public void rollback(final ContributionResponse response, final boolean compensation) {
        final SagaStatus expected = compensation ? SagaStatus.COMPENSATING : SagaStatus.STARTED;
        final Optional<Saga> current = store.findSaga(response.sagaId())
                .filter(saga -> saga.contribution() == expected)
                .filter(saga -> saga.integrationId().equals(response.integrationId()))
                .filter(saga -> !compensation || saga.contributionId().filter(response.contributionId()::equals).isPresent());
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        integration.cancel(response.failures());
        final Saga next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), Optional.of(response.contributionId()),
                SagaStatus.CANCELLED, compensation ? Optional.of(SagaStatus.CANCELLED) : Optional.empty());
        store.commit(integration, next, List.of());
    }
}
