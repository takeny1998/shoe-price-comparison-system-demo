package demo.integration.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.integration.application.saga.SagaStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ObservationOutboxRepository {
    Optional<ApprovalSaga> findApprovalSaga(UUID sagaId);

    void saveApprovalSaga(ApprovalSaga saga);

    void saveObservationRequest(Transmission<?> message);

    record ApprovalSaga(UUID sagaId, UUID flowId, IntegrationId integrationId, UUID contributionId,
                        SagaStatus status) {}

    void saveCreationResponse(CreationResponse response);

    Optional<CreationResponse> findCreationResponse(UUID flowId);

    void queueCreationResponse(CreationResponse response);

    List<CreationResponse> findCreationResponsesByOutboxStatus(OutboxStatus status);

    void updateCreationResponseStatus(UUID messageId, OutboxStatus status);

    record CreationResponse(UUID messageId, UUID flowId, IntegrationId integrationId, ObservationId observationId,
                            long revision, IntegrationStatus status, Instant createdAt) {}
}
