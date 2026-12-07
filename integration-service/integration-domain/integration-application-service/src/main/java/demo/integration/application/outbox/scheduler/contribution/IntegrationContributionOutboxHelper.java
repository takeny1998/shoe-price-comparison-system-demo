package demo.integration.application.outbox.scheduler.contribution;

import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Contribution;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionOutboxHelper {
    private final IntegrationContributionOutboxRepository repository;

    public void updateOutboxMessage(final IntegrationContributionOutboxMessage message, final OutboxStatus status) {
        repository.updateContributionRequestStatus(message.messageId(), status);
    }

    public void saveContributionRequest(final ContributionSaga saga, final Contribution payload) {
        repository.saveContributionRequest(new IntegrationContributionOutboxMessage(UUID.randomUUID(), saga,
                IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME, payload));
    }

    public void saveCancellationRequest(final ContributionSaga saga, final Cancellation payload) {
        repository.saveContributionRequest(new IntegrationContributionOutboxMessage(UUID.randomUUID(), saga,
                IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME, payload));
    }

    public Optional<ContributionSaga> findContributionSaga(final UUID sagaId) {
        return repository.findContributionSaga(sagaId);
    }

    public void saveContributionSaga(final ContributionSaga saga) {
        repository.saveContributionSaga(saga);
    }

    public List<IntegrationContributionOutboxMessage> findReadyRequests() {
        return repository.findContributionRequestsByStatus(OutboxStatus.STARTED).stream()
                .filter(message -> message.saga().status() == switch (message.payload()) {
                    case Contribution ignored -> SagaStatus.STARTED;
                    case Cancellation ignored -> SagaStatus.COMPENSATING;
                })
                .toList();
    }
}
