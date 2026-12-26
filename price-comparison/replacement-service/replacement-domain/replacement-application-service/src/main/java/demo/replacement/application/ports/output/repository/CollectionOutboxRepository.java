package demo.replacement.application.ports.output.repository;

import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionOutboxRepository {
    void save(CollectionOutboxMessage message);

    Optional<CollectionOutboxMessage> findBySagaIdAndTypeAndSagaStatus(UUID sagaId, String type, SagaStatus status);

    List<CollectionOutboxMessage> findByTypeAndStatus(String type, OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
