package demo.integration.application;

import demo.integration.application.mapper.IntegrationDataMapper;

import java.util.Optional;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository.ContributionSaga;
import demo.integration.application.ports.output.repository.IntegrationSagaStatus;
import demo.integration.domain.IntegrationDomainService;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.event.IntegrationCreatedEvent;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationCreateHelper {
    private final IntegrationRepository repository;
    private final IntegrationContributionOutboxRepository contributions;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    public IntegrationCreatedEvent createIntegration(final CreationRequest request) {
        final IntegrationCreatedEvent event = domain.createIntegration(mapper.toIntegration(request));
        final Integration integration = event.integration();
        final ContributionSaga saga = new ContributionSaga(UUID.randomUUID(), request.flowId(), integration.id(),
                Optional.empty(), IntegrationSagaStatus.STARTED);
        repository.saveCreated(integration, request.flowId());
        contributions.saveContributionSaga(saga);
        contributions.saveContributionRequest(mapper.toTransmission(saga.sagaId(), saga.flowId(), mapper.toContribution(event)));
        return event;
    }
}
