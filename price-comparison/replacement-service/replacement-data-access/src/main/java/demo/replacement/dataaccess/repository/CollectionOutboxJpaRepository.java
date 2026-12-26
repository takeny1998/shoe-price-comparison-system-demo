package demo.replacement.dataaccess.repository;

import demo.replacement.dataaccess.entity.CollectionOutboxEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;

public interface CollectionOutboxJpaRepository extends JpaRepository<CollectionOutboxEntity, UUID> {
    Optional<CollectionOutboxEntity> findByMessageIdAndOutboxStatus(UUID id, OutboxStatus status);
    Optional<CollectionOutboxEntity> findFirstBySagaIdAndTypeAndSagaStatusOrderByCreatedAtAscMessageIdAsc(UUID sagaId, String type, SagaStatus status);
    List<CollectionOutboxEntity> findByTypeAndOutboxStatusOrderByCreatedAtAscMessageIdAsc(String type, OutboxStatus status);
}
