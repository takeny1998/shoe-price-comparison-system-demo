package demo.integration.application.ports.output;

import demo.common.domain.IntegrationId;
import demo.integration.application.ports.output.IntegrationRequestOutbox.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationContributionOutbox {
    Optional<ContributionSaga> findContributionSaga(UUID sagaId);

    void saveContributionSaga(ContributionSaga saga);

    void saveContributionRequest(Transmission message);

    record ContributionSaga(UUID sagaId, UUID flowId, IntegrationId integrationId,
                            Optional<UUID> contributionId, IntegrationSagaStatus status) {}
}
