package demo.replacement.dataaccess.outbox.adapter;

import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.ports.output.repository.MarketOutboxRepository;
import demo.replacement.dataaccess.outbox.mapper.MarketOutboxDataAccessMapper;
import demo.replacement.dataaccess.outbox.repository.MarketOutboxJpaRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class MarketOutboxRepositoryImpl implements MarketOutboxRepository {
    private final MarketOutboxJpaRepository repository;

    private final MarketOutboxDataAccessMapper mapper;

    @Override
    public void save(final MarketOutboxMessage message) {
        repository.save(mapper.toEntity(message));
    }

    @Override
    public Optional<MarketOutboxMessage> findBySagaIdAndType(final UUID sagaId, final String type) {
        return repository.findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(sagaId, type)
                .map(mapper::toDomain);
    }

    @Override
    public List<MarketOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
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
