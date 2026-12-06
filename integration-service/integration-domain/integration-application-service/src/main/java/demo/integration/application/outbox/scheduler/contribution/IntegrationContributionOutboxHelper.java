package demo.integration.application.outbox.scheduler.contribution;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Contribution;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionOutboxHelper {
    private final IntegrationContributionOutboxRepository repository;

    public void updateOutboxMessage(final IntegrationRequestOutboxMessage<?> message, final OutboxStatus status) {
        repository.updateRequestStatus(message.messageId(), status);
    }

    public void saveContributionRequest(final ContributionSaga saga, final Contribution payload) {
        repository.saveContributionRequest(new IntegrationRequestOutboxMessage<>(UUID.randomUUID(), saga.sagaId(), saga.flowId(), payload));
    }

    public void saveCancellationRequest(final ContributionSaga saga, final Cancellation payload) {
        repository.saveContributionRequest(new IntegrationRequestOutboxMessage<>(UUID.randomUUID(), saga.sagaId(), saga.flowId(), payload));
    }

    public Optional<ContributionSaga> findContributionSaga(final UUID sagaId) {
        return repository.findContributionSaga(sagaId);
    }

    public void saveContributionSaga(final ContributionSaga saga) {
        repository.saveContributionSaga(saga);
    }

    public boolean canPublish(final UUID sagaId, final SagaStatus status) {
        return repository.findContributionSaga(sagaId).filter(saga -> saga.status() == status).isPresent();
    }
}
