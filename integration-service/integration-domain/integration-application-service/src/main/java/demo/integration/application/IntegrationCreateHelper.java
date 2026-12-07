package demo.integration.application;

import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.domain.IntegrationDomainService;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.event.IntegrationCreatedEvent;
import demo.saga.SagaStatus;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class IntegrationCreateHelper {
    private final IntegrationRepository repository;
    private final IntegrationContributionOutboxHelper contributions;
    private final IntegrationDomainService domain;
    private final IntegrationDataMapper mapper;

    @Transactional
    public IntegrationCreatedEvent createIntegration(final CreationRequest request) {
        final IntegrationCreatedEvent event = domain.createIntegration(mapper.toIntegration(request));
        final Integration integration = event.integration();
        final ContributionSaga saga = new ContributionSaga(UUID.randomUUID(), request.flowId(), integration.integrationId(),
                Optional.empty(), SagaStatus.STARTED, integration.status());
        repository.saveCreated(integration, request.flowId());
        contributions.saveContributionRequest(saga, mapper.toContribution(event));
        return event;
    }
}
