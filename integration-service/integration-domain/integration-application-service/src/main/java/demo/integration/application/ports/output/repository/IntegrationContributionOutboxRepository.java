package demo.integration.application.ports.output.repository;

import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationContributionOutboxRepository {
    Optional<ContributionSaga> findContributionSaga(UUID sagaId);

    void saveContributionSaga(ContributionSaga saga);

    void saveContributionRequest(IntegrationContributionOutboxMessage message);

    List<IntegrationContributionOutboxMessage> findContributionRequestsByStatus(OutboxStatus status);

    void updateContributionRequestStatus(UUID messageId, OutboxStatus status);
}
