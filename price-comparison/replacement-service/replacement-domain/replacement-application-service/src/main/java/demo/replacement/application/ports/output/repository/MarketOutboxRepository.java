package demo.replacement.application.ports.output.repository;

import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MarketOutboxRepository {
    void save(MarketOutboxMessage message);

    Optional<MarketOutboxMessage> findBySagaIdAndTypeAndSagaStatus(UUID sagaId, String type, SagaStatus status);

    List<MarketOutboxMessage> findByTypeAndStatus(String type, OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
