package demo.integration.application;

import demo.integration.domain.exception.IntegrationNotFoundException;
import demo.integration.application.ports.input.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationContributionOutbox;
import demo.integration.application.ports.output.IntegrationObservationOutbox;
import demo.integration.application.ports.output.IntegrationTransaction;
import demo.integration.application.ports.output.IntegrationObservationOutbox.ApprovalSaga;
import demo.integration.application.ports.output.IntegrationContributionOutbox.ContributionSaga;
import demo.integration.application.ports.output.IntegrationSagaStatus;
import demo.integration.domain.entity.Integration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionSaga {
    private final IntegrationRepository repository;
    private final IntegrationContributionOutbox contributions;
    private final IntegrationObservationOutbox observations;
    private final IntegrationTransaction transaction;
    private final IntegrationDataMapper mapper;

    public void process(final ContributionResponse response) {
        transaction.execute(() -> {
            final Optional<ContributionSaga> current = contributions.findContributionSaga(response.sagaId())
                    .filter(saga -> saga.status() == IntegrationSagaStatus.STARTED)
                    .filter(saga -> saga.integrationId().equals(response.integrationId()));
            if (current.isEmpty()) {
                return;
            }
            final ContributionSaga saga = current.get();
            final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                    () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
            integration.contribute();
            final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    Optional.of(response.contributionId()), IntegrationSagaStatus.COMPLETED);
            final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    response.contributionId(), IntegrationSagaStatus.PROCESSING);
            repository.save(integration);
            contributions.saveContributionSaga(contribution);
            observations.saveApprovalSaga(approval);
            observations.saveObservationRequest(mapper.toTransmission(approval.sagaId(), approval.flowId(), mapper.toApproval(integration)));
        });
    }

    public void rollback(final ContributionResponse response, final boolean compensation) {
        transaction.execute(() -> {
            final IntegrationSagaStatus expected = compensation ? IntegrationSagaStatus.COMPENSATING : IntegrationSagaStatus.STARTED;
            final Optional<ContributionSaga> current = contributions.findContributionSaga(response.sagaId())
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
                    Optional.of(response.contributionId()), IntegrationSagaStatus.CANCELLED);
            final Optional<ApprovalSaga> approval = compensation
                    ? Optional.of(new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                            response.contributionId(), IntegrationSagaStatus.CANCELLED))
                    : Optional.empty();
            repository.save(integration);
            contributions.saveContributionSaga(contribution);
            approval.ifPresent(observations::saveApprovalSaga);
        });
    }
}
