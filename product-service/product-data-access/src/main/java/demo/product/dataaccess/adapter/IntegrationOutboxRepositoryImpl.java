package demo.product.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.IntegrationRequest;
import demo.product.application.ports.output.repository.IntegrationOutboxRepository;
import demo.product.dataaccess.adapter.ProductMemoryTransaction.ApprovalKey;
import demo.product.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxRepositoryImpl implements IntegrationOutboxRepository {
    private final ProductMemoryTransaction transaction;
    private final IntegrationOutboxDataAccessMapper mapper = new IntegrationOutboxDataAccessMapper();

    @Override
    public void saveIntegrationRequest(final IntegrationOutboxMessage<IntegrationRequest> transmission) {
        synchronized (transaction) {
            queue(transmission);
        }
    }

    @Override
    public Optional<IntegrationOutboxMessage<?>> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().approvalResponses().get(new ApprovalKey(sagaId, cancellation))).map(mapper::toDomain);
        }
    }

    @Override
    public void saveApprovalResponse(final IntegrationOutboxMessage<ApprovalResponse> transmission) {
        synchronized (transaction) {
            transaction.state().approvalResponses().put(new ApprovalKey(transmission.payload().sagaId(), transmission.payload().cancellation()), mapper.toSnapshot(transmission));
            queue(transmission);
        }
    }

    @Override
    public void queue(final IntegrationOutboxMessage<?> transmission) {
        synchronized (transaction) {
            transaction.state().integrationPending().queue(transmission.messageId(), mapper.toSnapshot(transmission));
        }
    }

    @Override
    public List<IntegrationOutboxMessage<?>> findByTypeAndStatus(final IntegrationOutboxMessage.Type type, final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().integrationPending().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(type))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().integrationPending().updateStatus(messageId, status);
        }
    }
}
