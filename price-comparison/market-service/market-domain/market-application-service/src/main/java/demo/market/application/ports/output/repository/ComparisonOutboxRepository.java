package demo.market.application.ports.output.repository;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;

public interface ComparisonOutboxRepository {
    void save(ComparisonOutboxMessage message);

    Optional<ComparisonOutboxMessage> findById(UpdateId updateId);

    List<ComparisonOutboxMessage> findByOutboxStatus(OutboxStatus status);
}
