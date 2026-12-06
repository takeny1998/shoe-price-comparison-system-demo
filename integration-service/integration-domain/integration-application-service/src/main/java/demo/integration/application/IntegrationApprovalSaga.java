package demo.integration.application;

import demo.integration.domain.exception.IntegrationNotFoundException;
import demo.integration.application.ports.input.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Cancellation;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Release;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ApprovalSaga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ContributionSaga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.SagaStatus;
import demo.integration.domain.IntegrationDomainService;
import demo.integration.domain.entity.Integration;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationApprovalSaga {
    private final IntegrationRepository repository;
    private final IntegrationWorkflowStore store;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public void process(final ApprovalResponse response) {
        final Optional<ApprovalSaga> current = pending(response, SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final ApprovalSaga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        domain.approveIntegration(integration);
        final ApprovalSaga approved = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                saga.contributionId(), SagaStatus.COMPLETED);
        store.commit(integration, Optional.empty(), Optional.of(approved),
                List.of(mapper.toTransmission(saga.sagaId(), saga.flowId(), new Release(saga.integrationId()))));
    }

    public void rollback(final ApprovalResponse response, final boolean cancelled) {
        final Optional<ApprovalSaga> current = pending(response, cancelled ? SagaStatus.COMPENSATING : SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final ApprovalSaga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        if (cancelled) {
            integration.cancel(response.failures());
            final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    saga.contributionId(), SagaStatus.CANCELLED);
            final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                    Optional.of(saga.contributionId()), SagaStatus.CANCELLED);
            store.commit(integration, Optional.of(contribution), Optional.of(approval), List.of());
            return;
        }
        domain.startIntegrationCancellation(integration, response.failures());
        final ApprovalSaga approval = new ApprovalSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                saga.contributionId(), SagaStatus.COMPENSATING);
        final ContributionSaga contribution = new ContributionSaga(saga.sagaId(), saga.flowId(), saga.integrationId(),
                Optional.of(saga.contributionId()), SagaStatus.COMPENSATING);
        store.commit(integration, Optional.of(contribution), Optional.of(approval),
                List.of(mapper.toTransmission(saga.sagaId(), saga.flowId(), new Cancellation(saga.integrationId()))));
    }

    private Optional<ApprovalSaga> pending(final ApprovalResponse response, final SagaStatus status) {
        return store.findApprovalSaga(response.sagaId())
                .filter(saga -> saga.status() == status && saga.integrationId().equals(response.integrationId()));
    }
}
