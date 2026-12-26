package demo.replacement.dataaccess.adapter;

import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.ports.output.repository.MarketOutboxRepository;
import demo.replacement.dataaccess.mapper.MarketOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MarketOutboxRepositoryImpl implements MarketOutboxRepository {
    private final ReplacementMemoryTransaction transaction;
    private final MarketOutboxDataAccessMapper mapper;

    @Override
    public void save(final MarketOutboxMessage message) {
        transaction.writableState().market().save(message.messageId(), mapper.toEntity(message));
    }

    @Override
    public Optional<MarketOutboxMessage> findBySagaIdAndTypeAndSagaStatus(final UUID sagaId, final String type, final SagaStatus status) {
        return transaction.state().market().findAll().stream()
                .filter(entity -> entity.sagaId().equals(sagaId) && entity.type().equals(type) && entity.sagaStatus() == status)
                .map(mapper::toDomain).findFirst();
    }

    @Override
    public List<MarketOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        return transaction.state().market().findByStatus(status).stream()
                .filter(entity -> entity.type().equals(type))
                .map(mapper::toDomain).toList();
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        transaction.writableState().market().updateStatus(messageId, status);
    }
}
