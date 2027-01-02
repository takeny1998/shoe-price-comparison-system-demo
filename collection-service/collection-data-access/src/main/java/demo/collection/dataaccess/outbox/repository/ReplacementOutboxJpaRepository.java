package demo.collection.dataaccess.outbox.repository;

import demo.collection.dataaccess.outbox.entity.ReplacementOutboxEntity;
import demo.outbox.OutboxStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReplacementOutboxJpaRepository extends JpaRepository<ReplacementOutboxEntity, UUID> {
    Optional<ReplacementOutboxEntity> findByMessageIdAndOutboxStatus(UUID id, OutboxStatus status);
    Optional<ReplacementOutboxEntity> findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(UUID sagaId, String type);

    List<ReplacementOutboxEntity> findByTypeAndOutboxStatusOrderByCreatedAtAscMessageIdAsc(
            String type, OutboxStatus status);
}
