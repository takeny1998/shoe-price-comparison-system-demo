package demo.collection.dataaccess.repository;

import demo.collection.dataaccess.entity.ReplacementOutboxEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import demo.outbox.OutboxStatus;

public interface ReplacementOutboxJpaRepository extends JpaRepository<ReplacementOutboxEntity, UUID> {
    Optional<ReplacementOutboxEntity> findByMessageIdAndOutboxStatus(UUID id, OutboxStatus status);
    Optional<ReplacementOutboxEntity> findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(UUID sagaId, String type);
    List<ReplacementOutboxEntity> findByTypeAndOutboxStatusOrderByCreatedAtAscMessageIdAsc(String type, OutboxStatus status);
}
