package demo.market.dataaccess.outbox.adapter;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.ports.output.repository.ComparisonOutboxRepository;
import demo.market.dataaccess.outbox.mapper.ComparisonOutboxDataAccessMapper;
import demo.market.dataaccess.outbox.repository.ComparisonOutboxJpaRepository;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public final class ComparisonOutboxRepositoryImpl implements ComparisonOutboxRepository {
    private final ComparisonOutboxJpaRepository repository;

    private final ComparisonOutboxDataAccessMapper mapper;

    @Override
    public void save(final ComparisonOutboxMessage message) {
        repository.save(mapper.toEntity(message));
    }

    @Override
    public Optional<ComparisonOutboxMessage> findById(final UpdateId updateId) {
        return repository
                .findById(updateId.value())
                .map(mapper::toDomain);
    }

    @Override
    public List<ComparisonOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository
                .findByOutboxStatus(status)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
