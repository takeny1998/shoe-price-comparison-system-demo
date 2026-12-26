package demo.collection.dataaccess.adapter;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ProductReplacementEventPayload;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.collection.dataaccess.adapter.CollectionMemoryTransaction.ApprovalKey;
import demo.collection.dataaccess.entity.ReplacementOutboxEntity;
import demo.collection.dataaccess.mapper.ReplacementOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementOutboxRepositoryImpl implements ReplacementOutboxRepository {
    private final CollectionMemoryTransaction transaction;
    private final ReplacementOutboxDataAccessMapper mapper;

    @Override
    public void saveReplacementRequest(final ReplacementOutboxMessage<ProductReplacementEventPayload> transmission) {
        queue(transmission);
    }

    @Override
    public Optional<ReplacementOutboxMessage<?>> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        return Optional.ofNullable(transaction.state().approvalResponses().get(new ApprovalKey(sagaId, cancellation))).map(mapper::toDomain);
    }

    @Override
    public void saveApprovalResponse(final ReplacementOutboxMessage<ApprovalResponse> transmission) {
        transaction.writableState().approvalResponses().put(new ApprovalKey(transmission.payload().sagaId(),
                transmission.payload().cancellation()), mapper.toEntity(transmission));
        queue(transmission);
    }

    @Override
    public void queue(final ReplacementOutboxMessage<?> transmission) {
        transaction.writableState().replacementPending().queue(transmission.messageId(), mapper.toEntity(transmission));
    }

    @Override
    public List<ReplacementOutboxMessage<?>> findByTypeAndStatus(final ReplacementOutboxMessage.Type type, final OutboxStatus status) {
        final List<ReplacementOutboxMessage<?>> messages = new ArrayList<>();
        for (final ReplacementOutboxEntity entity : transaction.state().replacementPending().findByStatus(status)) {
            if (entity.type() == type) {
                messages.add(mapper.toDomain(entity));
            }
        }
        return messages;
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        transaction.writableState().replacementPending().updateStatus(messageId, status);
    }
}
