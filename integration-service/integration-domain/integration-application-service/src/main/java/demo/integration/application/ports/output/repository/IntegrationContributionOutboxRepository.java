package demo.integration.application.ports.output.repository;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.outbox.OutboxStatus;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationContributionOutboxRepository {
    Optional<ContributionSaga> findContributionSaga(UUID sagaId);

    void saveContributionSaga(ContributionSaga saga);

    void saveContributionRequest(IntegrationRequestOutboxMessage<?> message);

    void updateRequestStatus(UUID messageId, OutboxStatus status);
}
