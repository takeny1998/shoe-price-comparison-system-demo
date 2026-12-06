package demo.integration.application.ports.output;

import demo.common.domain.IntegrationId;
import demo.integration.application.ports.output.IntegrationRequestOutbox.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationObservationOutbox {
    Optional<ApprovalSaga> findApprovalSaga(UUID sagaId);

    void saveApprovalSaga(ApprovalSaga saga);

    void saveObservationRequest(Transmission message);

    record ApprovalSaga(UUID sagaId, UUID flowId, IntegrationId integrationId, UUID contributionId,
                        IntegrationSagaStatus status) {}
}
