package demo.integration.application.saga;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.input.ApprovalResponseInputPort;
import demo.integration.application.ports.output.message.IntegrationOutbox.Cancel;
import demo.integration.application.ports.output.message.IntegrationOutbox.Release;
import demo.integration.application.ports.output.repository.IntegrationCommitPort;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.repository.IntegrationRepository.SagaRow;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.service.IntegrationDomainService;

import java.util.Optional;

public final class IntegrationApprovalSaga implements ApprovalResponseInputPort {
    private final IntegrationRepository repository;
    private final IntegrationCommitPort commits;
    private final IntegrationDomainService domain;

    public IntegrationApprovalSaga(IntegrationRepository repository, IntegrationCommitPort commits,
                                   IntegrationDomainService domain) {
        this.repository = repository;
        this.commits = commits;
        this.domain = domain;
    }

    @Override
    public void handle(Response response) {
        Optional<SagaRow> saved = repository.byIntegration(new IntegrationId(response.integrationId()))
                .filter(row -> row.sagaId().equals(response.sagaId()) && row.status() == SagaStatus.PROCESSING);
        if (saved.isEmpty()) {
            return;
        }
        if (response.status() == IntegrationApprovalStatus.APPROVED) {
            process(saved.get());
        } else if (response.status() == IntegrationApprovalStatus.FAILED) {
            rollback(saved.get(), response);
        }
    }

    private void process(SagaRow row) {
        Integration approved = domain.approveIntegration(row.integration()).integration();
        commits.commit(new SagaRow(approved, row.eventId(), row.sagaId(), SagaStatus.SUCCEEDED),
                Optional.of(new Release(row.sagaId(), approved.id().value())));
    }

    private void rollback(SagaRow row, Response response) {
        Integration cancelling = domain.initCancellation(row.integration(), response.reasons());
        commits.commit(new SagaRow(cancelling, row.eventId(), row.sagaId(), SagaStatus.COMPENSATING),
                Optional.of(new Cancel(row.sagaId(), cancelling.id().value())));
    }
}
