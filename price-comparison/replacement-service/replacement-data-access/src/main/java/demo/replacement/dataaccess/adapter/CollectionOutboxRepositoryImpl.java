package demo.replacement.dataaccess.adapter;

import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.ports.output.repository.CollectionOutboxRepository;
import demo.replacement.dataaccess.mapper.CollectionOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CollectionOutboxRepositoryImpl implements CollectionOutboxRepository {
    private final ReplacementMemoryTransaction transaction;
    private final CollectionOutboxDataAccessMapper mapper;

    @Override
    public void save(final CollectionOutboxMessage message) {
        transaction.writableState().collection().save(message.messageId(), mapper.toEntity(message));
    }

    @Override
    public Optional<CollectionOutboxMessage> findBySagaIdAndTypeAndSagaStatus(final UUID sagaId, final String type, final SagaStatus status) {
        return transaction.state().collection().findAll().stream()
                .filter(entity -> entity.sagaId().equals(sagaId) && entity.type().equals(type) && entity.sagaStatus() == status)
                .map(mapper::toDomain).findFirst();
    }

    @Override
    public List<CollectionOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        return transaction.state().collection().findByStatus(status).stream()
                .filter(entity -> entity.type().equals(type))
                .map(mapper::toDomain).toList();
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        transaction.writableState().collection().updateStatus(messageId, status);
    }
}
