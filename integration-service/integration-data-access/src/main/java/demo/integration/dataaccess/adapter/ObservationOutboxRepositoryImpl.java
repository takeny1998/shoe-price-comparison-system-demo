package demo.integration.dataaccess.adapter;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ObservationOutboxRepositoryImpl implements ObservationOutboxRepository {
    private final IntegrationMemoryTransaction transaction;

    @Override
    public Optional<ApprovalSaga> findApprovalSaga(final UUID sagaId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().approvals().get(sagaId));
        }
    }

    @Override
    public void saveApprovalSaga(final ApprovalSaga saga) {
        synchronized (transaction) {
            transaction.state().approvals().put(saga.sagaId(), saga);
        }
    }

    @Override
    public void saveObservationRequest(final IntegrationRequestOutboxMessage<?> message) {
        synchronized (transaction) {
            transaction.state().requests().queue(message.messageId(), message);
        }
    }

    @Override
    public Optional<CreationResponse> findCreationResponse(final UUID flowId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().responses().get(flowId));
        }
    }

    @Override
    public void saveCreationResponse(final CreationResponse response) {
        synchronized (transaction) {
            transaction.state().responses().put(response.flowId(), response);
            queueCreationResponse(response);
        }
    }

    @Override
    public void queueCreationResponse(final CreationResponse response) {
        synchronized (transaction) {
            transaction.state().pendingResponses().queue(response.messageId(), response);
        }
    }

    @Override
    public List<CreationResponse> findCreationResponsesByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingResponses().findByStatus(status);
        }
    }

    @Override
    public void updateCreationResponseStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pendingResponses().updateStatus(messageId, status);
        }
    }

    @Override
    public void updateRequestStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().requests().updateStatus(messageId, status);
        }
    }
}
