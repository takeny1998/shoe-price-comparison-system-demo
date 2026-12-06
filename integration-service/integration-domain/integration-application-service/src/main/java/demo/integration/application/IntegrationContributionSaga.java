package demo.integration.application;

import demo.integration.domain.exception.IntegrationNotFoundException;
import demo.integration.application.ports.input.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ApprovalSaga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ContributionSaga;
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
        final Optional<ContributionSaga> current = store.findContributionSaga(response.sagaId())
                .filter(saga -> saga.status() == SagaStatus.STARTED)
                .filter(saga -> saga.integrationId().equals(response.integrationId()));
        if (current.isEmpty()) {
            return;
        }
        final ContributionSaga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        integration.contribute();
        final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                Optional.of(response.contributionId()), SagaStatus.COMPLETED);
        final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                response.contributionId(), SagaStatus.PROCESSING);
        store.commit(integration, Optional.of(contribution), Optional.of(approval),
                List.of(mapper.toTransmission(approval.sagaId(), approval.flowId(), mapper.toApproval(integration))));
    }

    public void rollback(final ContributionResponse response, final boolean compensation) {
        final SagaStatus expected = compensation ? SagaStatus.COMPENSATING : SagaStatus.STARTED;
        final Optional<ContributionSaga> current = store.findContributionSaga(response.sagaId())
                .filter(saga -> saga.status() == expected)
                .filter(saga -> saga.integrationId().equals(response.integrationId()))
                .filter(saga -> !compensation || saga.contributionId().filter(response.contributionId()::equals).isPresent());
        if (current.isEmpty()) {
            return;
        }
        final ContributionSaga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        integration.cancel(response.failures());
        final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                Optional.of(response.contributionId()), SagaStatus.CANCELLED);
        final Optional<ApprovalSaga> approval = compensation
                ? Optional.of(new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                        response.contributionId(), SagaStatus.CANCELLED))
                : Optional.empty();
        store.commit(integration, Optional.of(contribution), approval, List.of());
    }
}
