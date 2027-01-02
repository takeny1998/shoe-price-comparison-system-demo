package demo.replacement.dataaccess.outbox.repository;

import demo.outbox.OutboxStatus;
import demo.replacement.dataaccess.outbox.entity.CollectionOutboxEntity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionOutboxJpaRepository extends JpaRepository<CollectionOutboxEntity, UUID> {
    Optional<CollectionOutboxEntity> findByMessageIdAndOutboxStatus(UUID id, OutboxStatus status);
    Optional<CollectionOutboxEntity> findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(UUID sagaId, String type);

    List<CollectionOutboxEntity> findByTypeAndOutboxStatusOrderByCreatedAtAscMessageIdAsc(
            String type, OutboxStatus status);
}
