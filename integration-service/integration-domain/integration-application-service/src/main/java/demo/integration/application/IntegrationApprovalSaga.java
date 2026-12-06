package demo.integration.application;

import demo.integration.domain.exception.IntegrationNotFoundException;
import demo.integration.application.ports.input.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationWorkflowStore;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Cancellation;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Release;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Saga;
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
        final Optional<Saga> current = pending(response, SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        domain.approveIntegration(integration);
        final Saga next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), saga.contributionId(),
                SagaStatus.COMPLETED, Optional.of(SagaStatus.COMPLETED));
        store.commit(integration, next, List.of(mapper.toTransmission(next, new Release(saga.integrationId()))));
    }

    public void rollback(final ApprovalResponse response, final boolean cancelled) {
        final Optional<Saga> current = pending(response, cancelled ? SagaStatus.COMPENSATING : SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final Saga saga = current.get();
        final Integration integration = repository.findById(saga.integrationId()).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + saga.integrationId()));
        if (cancelled) {
            integration.cancel(response.failures());
            store.commit(integration, new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), saga.contributionId(),
                    SagaStatus.CANCELLED, Optional.of(SagaStatus.CANCELLED)), List.of());
            return;
        }
        domain.startIntegrationCancellation(integration, response.failures());
        final Saga next = new Saga(saga.sagaId(), saga.flowId(), saga.integrationId(), saga.contributionId(),
                SagaStatus.COMPENSATING, Optional.of(SagaStatus.COMPENSATING));
        store.commit(integration, next, List.of(mapper.toTransmission(next, new Cancellation(saga.integrationId()))));
    }

    private Optional<Saga> pending(final ApprovalResponse response, final SagaStatus status) {
        return store.findSaga(response.sagaId())
                .filter(saga -> saga.approval().filter(status::equals).isPresent() && saga.integrationId().equals(response.integrationId()));
    }
}
