package demo.replacement.dataaccess.outbox.adapter;

import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.ports.output.repository.CollectionOutboxRepository;
import demo.replacement.dataaccess.outbox.mapper.CollectionOutboxDataAccessMapper;
import demo.replacement.dataaccess.outbox.repository.CollectionOutboxJpaRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class CollectionOutboxRepositoryImpl implements CollectionOutboxRepository {
    private final CollectionOutboxJpaRepository repository;

    private final CollectionOutboxDataAccessMapper mapper;

    @Override
    public void save(final CollectionOutboxMessage message) {
        repository.save(mapper.toEntity(message));
    }

    @Override
    public Optional<CollectionOutboxMessage> findBySagaIdAndType(final UUID sagaId, final String type) {
        return repository.findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(sagaId, type)
                .map(mapper::toDomain);
    }

    @Override
    public List<CollectionOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        return repository.findByTypeAndOutboxStatusOrderByCreatedAtAscMessageIdAsc(type, status)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        repository.findByMessageIdAndOutboxStatus(messageId, OutboxStatus.STARTED)
                .ifPresent(entity -> repository.save(entity.withOutboxStatus(status)));
    }
}
