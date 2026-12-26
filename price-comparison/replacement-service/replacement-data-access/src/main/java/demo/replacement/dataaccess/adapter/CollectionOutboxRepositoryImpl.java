package demo.replacement.dataaccess.adapter;

import demo.replacement.application.ports.output.repository.CollectionOutboxRepository;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.dataaccess.mapper.CollectionOutboxDataAccessMapper;
import demo.replacement.dataaccess.repository.CollectionOutboxJpaRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import demo.saga.SagaStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CollectionOutboxRepositoryImpl implements CollectionOutboxRepository {
    private final CollectionOutboxJpaRepository repository;
    private final CollectionOutboxDataAccessMapper mapper;
    @Override
    public void save(final CollectionOutboxMessage message) {
        repository.save(mapper.toEntity(message));
    }

    @Override
    public Optional<CollectionOutboxMessage> findBySagaIdAndTypeAndSagaStatus(final UUID sagaId, final String type, final SagaStatus status) {
        return repository.findFirstBySagaIdAndTypeAndSagaStatusOrderByCreatedAtAscMessageIdAsc(sagaId, type, status)
                .map(mapper::toDomain);
    }

    @Override
    public List<CollectionOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        return repository.findByTypeAndOutboxStatusOrderByCreatedAtAscMessageIdAsc(type, status)
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        repository.findByMessageIdAndOutboxStatus(messageId, OutboxStatus.STARTED)
                .ifPresent(entity -> repository.save(entity.withOutboxStatus(status)));
    }
}
