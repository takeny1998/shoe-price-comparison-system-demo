package demo.integration.application.ports.output.repository;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ObservationOutboxRepository {
    Optional<ApprovalSaga> findApprovalSaga(UUID sagaId);

    void saveApprovalSaga(ApprovalSaga saga);

    void saveObservationRequest(IntegrationRequestOutboxMessage<?> message);

    void saveCreationResponse(CreationResponse response);

    Optional<CreationResponse> findCreationResponse(UUID flowId);

    void queueCreationResponse(CreationResponse response);

    List<CreationResponse> findCreationResponsesByOutboxStatus(OutboxStatus status);

    void updateCreationResponseStatus(UUID messageId, OutboxStatus status);

    void updateRequestStatus(UUID messageId, OutboxStatus status);
}
