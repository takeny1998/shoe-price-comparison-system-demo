package demo.market.dataaccess.outbox.adapter;

import demo.market.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.market.application.ports.output.repository.ReplacementOutboxRepository;
import demo.market.dataaccess.outbox.mapper.ReplacementOutboxDataAccessMapper;
import demo.market.dataaccess.outbox.repository.ReplacementOutboxJpaRepository;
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
    public Optional<ReplacementOutboxMessage> findResponse(final UUID sagaId, final String type) {
        return repository
                .findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(sagaId, type)
                .map(mapper::toDomain);
    }

    @Override
    public void queueResponse(final ReplacementOutboxMessage response) {
        if (response.outboxStatus() != OutboxStatus.STARTED) {
            repository.save(mapper.toEntity(response).withOutboxStatus(OutboxStatus.STARTED));
        }
    }

    @Override
    public void saveResponse(final ReplacementOutboxMessage response) {
        repository.save(mapper.toEntity(response));
    }

    @Override
    public List<ReplacementOutboxMessage> findResponsesByOutboxStatus(final OutboxStatus status) {
        return repository
                .findByOutboxStatusOrderByCreatedAtAscMessageIdAsc(status)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void updateResponseStatus(final UUID messageId, final OutboxStatus status) {
        repository.findByMessageIdAndOutboxStatus(messageId, OutboxStatus.STARTED)
                .ifPresent(entity -> repository.save(entity.withOutboxStatus(status)));
    }
}
