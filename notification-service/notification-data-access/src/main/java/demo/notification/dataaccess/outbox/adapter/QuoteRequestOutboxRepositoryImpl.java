package demo.notification.dataaccess.outbox.adapter;

import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.dataaccess.outbox.mapper.QuoteRequestDataAccessMapper;
import demo.notification.dataaccess.outbox.repository.QuoteRequestJpaRepository;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;

@RequiredArgsConstructor
@Component
public final class QuoteRequestOutboxRepositoryImpl implements QuoteRequestOutboxRepository {
    private final QuoteRequestJpaRepository repository;

    private final QuoteRequestDataAccessMapper mapper;

    @Override
    public void enqueue(final QuoteRequest request) {
        repository.save(mapper.toEntity(request));
    }

    @Override
    public List<QuoteRequest> pending() {
        return repository.findPending().stream().map(mapper::toDomain).toList();
    }

    @Override
    public void complete(final Key key) {
        repository.findById(mapper.toId(key)).ifPresent(entity -> {
            entity.complete();
            repository.save(entity);
        });
    }
}
