package demo.integration.application.ports.output.repository;

import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ObservationOutboxRepository {
    Optional<ApprovalSaga> findApprovalSaga(UUID sagaId);

    void saveApprovalSaga(ApprovalSaga saga);

    void saveObservationMessage(ObservationOutboxMessage<?> message);

    Optional<ObservationOutboxMessage<?>> findByTypeAndFlowId(Type type, UUID flowId);

    List<ObservationOutboxMessage<?>> findByTypeAndStatus(Type type, OutboxStatus status);

    void updateObservationMessageStatus(UUID messageId, OutboxStatus status);
}
