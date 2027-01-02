package demo.collection.dataaccess.outbox.adapter;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.collection.dataaccess.outbox.mapper.ReplacementOutboxDataAccessMapper;
import demo.collection.dataaccess.outbox.repository.ReplacementOutboxJpaRepository;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class ReplacementOutboxRepositoryImpl implements ReplacementOutboxRepository {
    private final ReplacementOutboxJpaRepository repository;

    private final ReplacementOutboxDataAccessMapper mapper;

    @Override
    public void save(final ReplacementOutboxMessage message) {
        repository.save(mapper.toEntity(message));
    }

    @Override
    public Optional<ReplacementOutboxMessage> findApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final String type =
                cancellation
                        ? ReplacementOutboxMessage.CANCELLATION_RESPONSE
                        : ReplacementOutboxMessage.APPROVAL_RESPONSE;
        return repository
                .findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(sagaId, type)
                .map(mapper::toDomain);
    }

    @Override
    public void queue(final ReplacementOutboxMessage message) {
        if (message.outboxStatus() != OutboxStatus.STARTED) {
            repository.save(mapper.toEntity(message).withOutboxStatus(OutboxStatus.STARTED));
        }
    }

    @Override
    public List<ReplacementOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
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
