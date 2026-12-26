package demo.replacement.application.ports.output.repository;

import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MarketOutboxRepository {
    void save(MarketOutboxMessage message);

    Optional<MarketOutboxMessage> findBySagaIdAndType(UUID sagaId, String type);

    List<MarketOutboxMessage> findByTypeAndStatus(String type, OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
