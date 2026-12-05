package demo.integration.application.service;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.mapper.IntegrationApplicationMapper;
import demo.integration.application.ports.input.IntegrationInputPort;
import demo.integration.application.ports.output.repository.IntegrationCommitPort;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.repository.IntegrationRepository.SagaRow;
import demo.integration.application.saga.SagaStatus;
import demo.integration.domain.event.IntegrationCreatedEvent;
import demo.integration.domain.service.IntegrationDomainService;

import java.util.Optional;
import java.util.UUID;

public final class IntegrationApplicationService implements IntegrationInputPort {
    private final IntegrationRepository repository;
    private final IntegrationCommitPort commits;
    private final IntegrationDomainService domain;
    private final IntegrationApplicationMapper mapper;

    public IntegrationApplicationService(IntegrationRepository repository, IntegrationCommitPort commits,
                                         IntegrationDomainService domain, IntegrationApplicationMapper mapper) {
        this.repository = repository;
        this.commits = commits;
        this.domain = domain;
        this.mapper = mapper;
    }

    @Override
    public IntegrationView start(Start input) {
        Optional<SagaRow> previous = repository.byEvent(input.eventId());
        if (previous.isPresent()) {
            return mapper.toView(previous.get());
        }
        IntegrationCreatedEvent event = domain.createIntegration(mapper.toIntegration(input));
        var saga = new SagaRow(event.integration(), input.eventId(), UUID.randomUUID(), SagaStatus.STARTED);
        commits.commit(saga, Optional.of(mapper.toContribution(saga)));
        return mapper.toView(saga);
    }

    @Override
    public Optional<IntegrationView> find(UUID integrationId) {
        return repository.byIntegration(new IntegrationId(integrationId)).map(mapper::toView);
    }
}
