package demo.notification.dataaccess.adapter;

import demo.notification.application.ports.output.repository.DeliveryOutbox;
import demo.notification.dataaccess.entity.DeliveryOutboxEntity;
import demo.notification.dataaccess.mapper.NotificationDataAccessMapper;
import demo.notification.dataaccess.mapper.QuoteRequestDataAccessMapper;
import demo.notification.dataaccess.repository.DeliveryOutboxJpaRepository;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;

@RequiredArgsConstructor
@Component
public final class DeliveryOutboxImpl implements DeliveryOutbox {
    private final DeliveryOutboxJpaRepository repository;

    private final NotificationDataAccessMapper mapper;

    private final QuoteRequestDataAccessMapper requestMapper;

    @Override
    public void enqueue(Key key) {
        repository.save(new DeliveryOutboxEntity(requestMapper.toId(key)));
    }

    @Override
    public List<Quote.Calculated> pending() {
        return repository.findUndelivered().stream().map(mapper::toCalculated).toList();
    }

    @Override
    public void complete(Key key) {
        repository.findById(requestMapper.toId(key)).ifPresent(entity -> {
            entity.complete();
            repository.save(entity);
        });
    }
}
