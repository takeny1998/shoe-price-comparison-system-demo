package demo.product.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.ProductOutboxMessage.IntegrationRequest;
import demo.product.application.ports.output.repository.IntegrationOutboxRepository;
import demo.product.dataaccess.adapter.ProductMemoryTransaction.ApprovalKey;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxRepositoryImpl implements IntegrationOutboxRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public void saveIntegrationRequest(final ProductOutboxMessage<IntegrationRequest> transmission) {
        synchronized (transaction) {
            queue(transmission);
        }
    }

    @Override
    public Optional<ProductOutboxMessage<?>> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().approvalResponses().get(new ApprovalKey(sagaId, cancellation)));
        }
    }

    @Override
    public void saveApprovalResponse(final ProductOutboxMessage<ApprovalResponse> transmission) {
        synchronized (transaction) {
            transaction.state().approvalResponses().put(new ApprovalKey(transmission.payload().sagaId(), transmission.payload().cancellation()), transmission);
            queue(transmission);
        }
    }

    @Override
    public void queue(final ProductOutboxMessage<?> transmission) {
        synchronized (transaction) {
            transaction.state().pending().queue(transmission.messageId(), transmission);
        }
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pending().updateStatus(messageId, status);
        }
    }
}
