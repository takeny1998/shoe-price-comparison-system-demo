package demo.integration.application;

import demo.common.domain.valueobject.ContributionStatus;
import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.transaction.IntegrationTransaction;
import demo.integration.domain.entity.Integration;
import demo.saga.SagaStatus;
import demo.saga.SagaStep;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionSaga implements SagaStep<ContributionResponse> {
    private final IntegrationRepository repository;
    private final IntegrationContributionOutboxHelper contributions;
    private final ObservationOutboxHelper observations;
    private final IntegrationTransaction transaction;
    private final IntegrationDataMapper mapper;

    private final IntegrationSagaHelper sagaHelper;

    @Override
    public void process(final ContributionResponse response) {
        transaction.execute(() -> {
            final Optional<ContributionSaga> current = contributions.findContributionSaga(response.sagaId())
                    .filter(saga -> saga.status() == SagaStatus.STARTED)
                    .filter(saga -> saga.integrationId().equals(response.integrationId()));
            if (current.isEmpty()) {
                return;
            }
            final ContributionSaga saga = current.get();
            final Integration integration = sagaHelper.findIntegration(saga.integrationId());
            integration.contribute();
            final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    Optional.of(response.contributionId()), sagaHelper.integrationStatusToSagaStatus(integration.status()), integration.status());
            final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    response.contributionId(), SagaStatus.PROCESSING, integration.status());
            repository.save(integration);
            contributions.saveContributionSaga(contribution);
            observations.saveApprovalRequest(approval, mapper.toApproval(integration));
        });
    }

    @Override
    public void rollback(final ContributionResponse response) {
        final boolean compensation = response.contributionStatus() == ContributionStatus.CANCELLED;
        transaction.execute(() -> {
            final SagaStatus expected = compensation ? SagaStatus.COMPENSATING : SagaStatus.STARTED;
            final Optional<ContributionSaga> current = contributions.findContributionSaga(response.sagaId())
                    .filter(saga -> saga.status() == expected)
                    .filter(saga -> saga.integrationId().equals(response.integrationId()))
                    .filter(saga -> !compensation || saga.contributionId().filter(response.contributionId()::equals).isPresent());
            if (current.isEmpty()) {
                return;
            }
            final ContributionSaga saga = current.get();
            final Integration integration = sagaHelper.findIntegration(saga.integrationId());
            integration.cancel(response.failures());
            final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    Optional.of(response.contributionId()), sagaHelper.integrationStatusToSagaStatus(integration.status()), integration.status());
            final Optional<ApprovalSaga> approval = compensation
                    ? Optional.of(new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                            response.contributionId(), sagaHelper.integrationStatusToSagaStatus(integration.status()), integration.status()))
                    : Optional.empty();
            repository.save(integration);
            contributions.saveContributionSaga(contribution);
            approval.ifPresent(observations::saveApprovalSaga);
        });
    }
}
