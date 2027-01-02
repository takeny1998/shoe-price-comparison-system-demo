package demo.market.dataaccess.outbox.repository;

import demo.market.dataaccess.outbox.entity.ReplacementOutboxEntity;
import demo.outbox.OutboxStatus;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReplacementOutboxJpaRepository extends JpaRepository<ReplacementOutboxEntity, UUID> {
    Optional<ReplacementOutboxEntity> findByMessageIdAndOutboxStatus(UUID id, OutboxStatus status);
    Optional<ReplacementOutboxEntity> findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(UUID sagaId, String type);
    List<ReplacementOutboxEntity> findByOutboxStatusOrderByCreatedAtAscMessageIdAsc(OutboxStatus status);
}
