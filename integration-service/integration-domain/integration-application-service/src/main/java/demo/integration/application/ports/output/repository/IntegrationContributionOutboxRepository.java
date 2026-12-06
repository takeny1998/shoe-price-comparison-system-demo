package demo.integration.application.ports.output.repository;

import demo.integration.application.saga.SagaStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationContributionOutboxRepository {
    Optional<ContributionSaga> findContributionSaga(UUID sagaId);

    void saveContributionSaga(ContributionSaga saga);

    void saveContributionRequest(Transmission<?> message);

    record ContributionSaga(UUID sagaId, UUID flowId, IntegrationId integrationId,
                            Optional<UUID> contributionId, SagaStatus status) {}
}
