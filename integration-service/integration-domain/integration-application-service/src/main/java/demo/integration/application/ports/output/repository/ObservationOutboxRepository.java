package demo.integration.application.ports.output.repository;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface ObservationOutboxRepository {
    Optional<ApprovalSaga> findApprovalSaga(UUID sagaId);

    void saveApprovalSaga(ApprovalSaga saga);

    void saveObservationRequest(Transmission message);

    record ApprovalSaga(UUID sagaId, UUID flowId, IntegrationId integrationId, UUID contributionId,
                        IntegrationSagaStatus status) {}
}
