package demo.integration.application.outbox.scheduler.observation;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Approval;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Release;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.integration.application.outbox.model.observation.IntegrationCreatedPayload;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ObservationOutboxHelper {
    private final ObservationOutboxRepository repository;

    public List<CreationResponse> findByOutboxStatus(final OutboxStatus status) {
        return repository.findCreationResponsesByOutboxStatus(status);
    }

    public void updateOutboxMessage(final CreationResponse message, final OutboxStatus status) {
        repository.updateCreationResponseStatus(message.messageId(), status);
    }
    public void updateOutboxMessage(final IntegrationRequestOutboxMessage<?> message, final OutboxStatus status) {
        repository.updateRequestStatus(message.messageId(), status);
    }

    public void saveApprovalRequest(final ApprovalSaga saga, final Approval payload) {
        repository.saveObservationRequest(new IntegrationRequestOutboxMessage<>(UUID.randomUUID(), saga.sagaId(), saga.flowId(), payload));
    }

    public void saveReleaseRequest(final ApprovalSaga saga, final Release payload) {
        repository.saveObservationRequest(new IntegrationRequestOutboxMessage<>(UUID.randomUUID(), saga.sagaId(), saga.flowId(), payload));
    }

    public Optional<ApprovalSaga> findApprovalSaga(final UUID sagaId) {
        return repository.findApprovalSaga(sagaId);
    }

    public void saveApprovalSaga(final ApprovalSaga saga) {
        repository.saveApprovalSaga(saga);
    }

    public void saveCreationResponse(final UUID flowId, final IntegrationCreatedPayload payload) {
        repository.saveCreationResponse(new CreationResponse(UUID.randomUUID(), flowId, payload));
    }

    public boolean replayCreationResponse(final UUID flowId) {
        final Optional<CreationResponse> response = repository.findCreationResponse(flowId);
        response.ifPresent(repository::queueCreationResponse);
        return response.isPresent();
    }

    public boolean canPublishApproval(final UUID sagaId) {
        return repository.findApprovalSaga(sagaId).filter(saga -> saga.status() == SagaStatus.PROCESSING).isPresent();
    }
}
