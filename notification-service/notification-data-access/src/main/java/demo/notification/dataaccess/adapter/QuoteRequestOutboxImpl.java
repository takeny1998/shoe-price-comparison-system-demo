package demo.notification.dataaccess.adapter;

import demo.notification.application.ports.output.repository.QuoteRequestOutbox;
import demo.notification.dataaccess.mapper.QuoteRequestDataAccessMapper;
import demo.notification.dataaccess.repository.QuoteRequestJpaRepository;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.entity.QuoteRequest.Key;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;

@RequiredArgsConstructor
@Component
public final class QuoteRequestOutboxImpl implements QuoteRequestOutbox {
    private final QuoteRequestJpaRepository repository;

    private final QuoteRequestDataAccessMapper mapper;

    @Override
    public void enqueue(QuoteRequest request) {
        repository.save(mapper.toEntity(request));
    }

    @Override
    public List<QuoteRequest> pending() {
        return repository.findPending().stream().map(mapper::toDomain).toList();
    }

    @Override
    public void complete(Key key) {
        repository.findById(mapper.toId(key)).ifPresent(entity -> {
            entity.complete();
            repository.save(entity);
        });
    }
}
