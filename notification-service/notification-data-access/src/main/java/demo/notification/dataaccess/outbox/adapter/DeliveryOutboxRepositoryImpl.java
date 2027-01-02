package demo.notification.dataaccess.outbox.adapter;

import demo.notification.application.ports.output.repository.DeliveryOutboxRepository;
import demo.notification.dataaccess.notification.mapper.NotificationDataAccessMapper;
import demo.notification.dataaccess.outbox.entity.DeliveryOutboxEntity;
import demo.notification.dataaccess.outbox.mapper.QuoteRequestDataAccessMapper;
import demo.notification.dataaccess.outbox.repository.DeliveryOutboxJpaRepository;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;

@RequiredArgsConstructor
@Component
public final class DeliveryOutboxRepositoryImpl implements DeliveryOutboxRepository {
    private final DeliveryOutboxJpaRepository repository;

    private final NotificationDataAccessMapper mapper;

    private final QuoteRequestDataAccessMapper requestMapper;

    @Override
    public void enqueue(final Key key) {
        repository.save(new DeliveryOutboxEntity(requestMapper.toId(key)));
    }

    @Override
    public List<Quote.Calculated> pending() {
        return repository.findUndelivered().stream().map(mapper::toCalculated).toList();
    }

    @Override
    public void complete(final Key key) {
        repository.findById(requestMapper.toId(key)).ifPresent(entity -> {
            entity.complete();
            repository.save(entity);
        });
    }
}
