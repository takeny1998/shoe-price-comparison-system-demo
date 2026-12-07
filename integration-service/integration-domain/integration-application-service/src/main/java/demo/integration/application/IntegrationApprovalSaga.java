package demo.integration.application;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.transaction.IntegrationTransaction;
import demo.integration.domain.IntegrationDomainService;
import demo.integration.domain.entity.Integration;
import demo.saga.SagaStatus;
import demo.saga.SagaStep;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationApprovalSaga implements SagaStep<ApprovalResponse> {
    private final IntegrationRepository repository;
    private final IntegrationContributionOutboxHelper contributions;
    private final ObservationOutboxHelper observations;
    private final IntegrationTransaction transaction;
    private final IntegrationDomainService domain;

    private final IntegrationSagaHelper sagaHelper;
    private final IntegrationDataMapper mapper = new IntegrationDataMapper();

    @Override
    public void process(final ApprovalResponse response) {
        transaction.execute(() -> {
            final Optional<ApprovalSaga> current = pending(response, SagaStatus.PROCESSING);
            if (current.isEmpty()) {
                return;
            }
            final ApprovalSaga saga = current.get();
            final Integration integration = domain.approveIntegration(
                    sagaHelper.findIntegration(saga.integrationId())).integration();
            final ApprovalSaga approved = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    saga.contributionId(), sagaHelper.integrationStatusToSagaStatus(integration.status()), integration.status());
            repository.save(integration);
            observations.saveApprovalSaga(approved);
            observations.saveReleaseRequest(approved);
        });
    }

    @Override
    public void rollback(final ApprovalResponse response) {
        final boolean cancelled = response.acceptanceStatus() == IntegrationApprovalStatus.CANCELLED;
        transaction.execute(() -> {
            final Optional<ApprovalSaga> current = pending(response, cancelled ? SagaStatus.COMPENSATING : SagaStatus.PROCESSING);
            if (current.isEmpty()) {
                return;
            }
            final ApprovalSaga saga = current.get();
            if (cancelled) {
                final Integration integration = sagaHelper.findIntegration(saga.integrationId());
                integration.cancel(response.failures());
                final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                        saga.contributionId(), sagaHelper.integrationStatusToSagaStatus(integration.status()), integration.status());
                final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                        Optional.of(saga.contributionId()), SagaStatus.COMPENSATED, integration.status());
                repository.save(integration);
                contributions.saveContributionSaga(contribution);
                observations.saveApprovalSaga(approval);
                return;
            }
            final Integration integration = domain.startIntegrationCancellation(
                    sagaHelper.findIntegration(saga.integrationId()), response.failures()).integration();
            final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    saga.contributionId(), sagaHelper.integrationStatusToSagaStatus(integration.status()), integration.status());
            final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    Optional.of(saga.contributionId()), SagaStatus.COMPENSATING, integration.status());
            repository.save(integration);
            contributions.saveContributionSaga(contribution);
            observations.saveApprovalSaga(approval);
            contributions.saveCancellationRequest(contribution, mapper.toCancellation(integration));
        });
    }

    private Optional<ApprovalSaga> pending(final ApprovalResponse response, final SagaStatus status) {
        return observations.findApprovalSaga(response.sagaId())
                .filter(saga -> saga.status() == status && saga.integrationId().equals(response.integrationId()));
    }
}
