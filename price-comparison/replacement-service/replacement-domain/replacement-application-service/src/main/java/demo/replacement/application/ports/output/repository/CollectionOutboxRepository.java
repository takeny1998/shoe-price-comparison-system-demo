package demo.replacement.application.ports.output.repository;

import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionOutboxRepository {
    void save(CollectionOutboxMessage message);

    Optional<CollectionOutboxMessage> findBySagaIdAndType(UUID sagaId, String type);

    List<CollectionOutboxMessage> findByTypeAndStatus(String type, OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
