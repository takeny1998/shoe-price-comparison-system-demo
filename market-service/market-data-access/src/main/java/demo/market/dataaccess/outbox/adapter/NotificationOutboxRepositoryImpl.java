package demo.market.dataaccess.outbox.adapter;

import demo.market.application.outbox.model.notification.NotificationOutboxMessage;
import demo.market.application.ports.output.repository.NotificationOutboxRepository;
import demo.market.dataaccess.outbox.mapper.NotificationOutboxDataAccessMapper;
import demo.market.dataaccess.outbox.repository.NotificationOutboxJpaRepository;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class NotificationOutboxRepositoryImpl implements NotificationOutboxRepository {
    private final NotificationOutboxJpaRepository repository;

    private final NotificationOutboxDataAccessMapper mapper;

    @Override
    public void save(final NotificationOutboxMessage message) {
        repository.save(mapper.toEntity(message));
    }

    @Override
    public List<NotificationOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository
                .findByOutboxStatusOrderByCreatedAtAscMessageIdAsc(status)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void updateStatus(final UUID messageId, final OutboxStatus status) {
        repository.findByMessageIdAndOutboxStatus(messageId, OutboxStatus.STARTED)
                .ifPresent(entity -> repository.save(entity.withOutboxStatus(status)));
    }
}
