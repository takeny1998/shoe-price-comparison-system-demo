package demo.notification.dataaccess.adapter;

import demo.notification.application.ports.output.repository.NotificationRepository;
import demo.notification.dataaccess.mapper.NotificationDataAccessMapper;
import demo.notification.dataaccess.mapper.QuoteRequestDataAccessMapper;
import demo.notification.dataaccess.repository.NotificationJpaRepository;
import demo.notification.domain.entity.Notification;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.event.NotificationEvaluatedEvent;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public final class NotificationRepositoryImpl implements NotificationRepository {
    private final NotificationJpaRepository repository;

    private final NotificationDataAccessMapper mapper;

    private final QuoteRequestDataAccessMapper requestMapper;

    @Override
    public Optional<Notification> find(final Key key) {
        return repository.findById(requestMapper.toId(key)).map(mapper::toDomain);
    }

    @Override
    public void save(final NotificationEvaluatedEvent event) {
        repository.save(mapper.toEntity(event));
    }
}
