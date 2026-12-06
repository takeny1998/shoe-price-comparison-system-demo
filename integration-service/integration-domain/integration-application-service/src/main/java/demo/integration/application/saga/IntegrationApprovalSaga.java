package demo.integration.application.saga;

import demo.integration.application.mapper.IntegrationDataMapper;

import demo.integration.domain.exception.IntegrationNotFoundException;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.integration.application.ports.output.transaction.IntegrationTransaction;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Cancellation;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Release;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.ApprovalSaga;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository.ContributionSaga;
import demo.integration.application.ports.output.repository.IntegrationSagaStatus;
import demo.integration.domain.IntegrationDomainService;
import demo.integration.domain.entity.Integration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationApprovalSaga {
    private final IntegrationRepository repository;
    private final IntegrationContributionOutboxRepository contributions;
    private final ObservationOutboxRepository observations;
    private final IntegrationTransaction transaction;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public void process(final ApprovalResponse response) {
        transaction.execute(() -> {
            final Optional<ApprovalSaga> current = pending(response, IntegrationSagaStatus.PROCESSING);
            if (current.isEmpty()) {
                return;
            }
            final ApprovalSaga saga = current.get();
            final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                    () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
            domain.approveIntegration(integration);
            final ApprovalSaga approved = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    saga.contributionId(), IntegrationSagaStatus.COMPLETED);
            repository.save(integration);
            observations.saveApprovalSaga(approved);
            observations.saveObservationRequest(mapper.toTransmission(saga.sagaId(), saga.flowId(), new Release(saga.integrationId())));
        });
    }

    public void rollback(final ApprovalResponse response, final boolean cancelled) {
        transaction.execute(() -> {
            final Optional<ApprovalSaga> current = pending(response, cancelled ? IntegrationSagaStatus.COMPENSATING : IntegrationSagaStatus.PROCESSING);
            if (current.isEmpty()) {
                return;
            }
            final ApprovalSaga saga = current.get();
            final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                    () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
            if (cancelled) {
                integration.cancel(response.failures());
                final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                        saga.contributionId(), IntegrationSagaStatus.CANCELLED);
                final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                        Optional.of(saga.contributionId()), IntegrationSagaStatus.CANCELLED);
                repository.save(integration);
                contributions.saveContributionSaga(contribution);
                observations.saveApprovalSaga(approval);
                return;
            }
            domain.startIntegrationCancellation(integration, response.failures());
            final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    saga.contributionId(), IntegrationSagaStatus.COMPENSATING);
            final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    Optional.of(saga.contributionId()), IntegrationSagaStatus.COMPENSATING);
            repository.save(integration);
            contributions.saveContributionSaga(contribution);
            observations.saveApprovalSaga(approval);
            contributions.saveContributionRequest(mapper.toTransmission(saga.sagaId(), saga.flowId(), new Cancellation(saga.integrationId())));
        });
    }

    private Optional<ApprovalSaga> pending(final ApprovalResponse response, final IntegrationSagaStatus status) {
        return observations.findApprovalSaga(response.sagaId())
                .filter(saga -> saga.status() == status && saga.integrationId().equals(response.integrationId()));
    }
}
