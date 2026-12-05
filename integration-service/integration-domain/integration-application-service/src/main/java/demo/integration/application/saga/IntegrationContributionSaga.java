package demo.integration.application.saga;

import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.mapper.IntegrationApplicationMapper;
import demo.integration.application.ports.input.ContributionResponseInputPort;
import demo.integration.application.ports.output.repository.IntegrationCommitPort;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.repository.IntegrationRepository.SagaRow;
import demo.integration.domain.event.IntegrationCancelledEvent;
import demo.integration.domain.service.IntegrationDomainService;

import java.util.List;
import java.util.Optional;

public final class IntegrationContributionSaga implements ContributionResponseInputPort {
    private final IntegrationRepository repository;
    private final IntegrationCommitPort commits;
    private final IntegrationDomainService domain;
    private final IntegrationApplicationMapper mapper;

    public IntegrationContributionSaga(IntegrationRepository repository, IntegrationCommitPort commits,
                                       IntegrationDomainService domain, IntegrationApplicationMapper mapper) {
        this.repository = repository;
        this.commits = commits;
        this.domain = domain;
        this.mapper = mapper;
    }

    @Override
    public void handle(Response response) {
        Optional<SagaRow> saved = repository.byIntegration(new IntegrationId(response.integrationId()))
                .filter(row -> row.sagaId().equals(response.sagaId()));
        if (saved.isEmpty()) {
            return;
        }
        SagaRow row = saved.get();
        if (row.status() == SagaStatus.STARTED && response.status() == ContributionStatus.COMPLETED) {
            process(row);
        } else if (row.status() == SagaStatus.STARTED && response.status() == ContributionStatus.FAILED
                || row.status() == SagaStatus.COMPENSATING && response.status() == ContributionStatus.CANCELLED) {
            rollback(row, response);
        }
    }

    private void process(SagaRow row) {
        var updated = new SagaRow(row.integration().contribute(), row.eventId(), row.sagaId(), SagaStatus.PROCESSING);
        commits.commit(updated, Optional.of(mapper.toApproval(updated)));
    }

    private void rollback(SagaRow row, Response response) {
        List<String> failures = row.status() == SagaStatus.STARTED ? response.reasons() : row.integration().failureMessages();
        IntegrationCancelledEvent cancelled = domain.cancelIntegration(row.integration(), failures);
        commits.commit(new SagaRow(cancelled.integration(), row.eventId(), row.sagaId(), SagaStatus.COMPENSATED),
                Optional.empty());
    }
}
