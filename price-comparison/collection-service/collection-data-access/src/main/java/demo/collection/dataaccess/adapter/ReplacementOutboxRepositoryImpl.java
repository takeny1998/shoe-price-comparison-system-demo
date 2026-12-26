package demo.collection.dataaccess.adapter;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.collection.dataaccess.mapper.ReplacementOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementOutboxRepositoryImpl implements ReplacementOutboxRepository {
    private final CollectionMemoryTransaction transaction;
    private final ReplacementOutboxDataAccessMapper mapper;

    @Override
    public void save(final ReplacementOutboxMessage message) {
        transaction.writableState().replacementPending().save(message.messageId(), mapper.toEntity(message));
    }

    @Override
    public Optional<ReplacementOutboxMessage> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final String type = cancellation ? ReplacementOutboxMessage.CANCELLATION_RESPONSE : ReplacementOutboxMessage.APPROVAL_RESPONSE;
        return transaction.state().replacementPending().findAll().stream()
                .filter(entity -> type.equals(entity.type()) && sagaId.equals(entity.sagaId()))
                .findFirst().map(mapper::toDomain);
    }

    @Override
    public void queue(final ReplacementOutboxMessage message) {
        transaction.writableState().replacementPending().queue(message.messageId(), mapper.toEntity(message));
    }

    @Override
    public List<ReplacementOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        return transaction.state().replacementPending().findByStatus(status).stream()
                .filter(entity -> type.equals(entity.type())).map(mapper::toDomain).toList();
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        transaction.writableState().replacementPending().updateStatus(messageId, status);
    }
}
