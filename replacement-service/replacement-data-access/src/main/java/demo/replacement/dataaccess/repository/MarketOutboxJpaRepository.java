package demo.replacement.dataaccess.repository;

import demo.replacement.dataaccess.entity.MarketOutboxEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import demo.outbox.OutboxStatus;

public interface MarketOutboxJpaRepository extends JpaRepository<MarketOutboxEntity, UUID> {
    Optional<MarketOutboxEntity> findByMessageIdAndOutboxStatus(UUID id, OutboxStatus status);
    Optional<MarketOutboxEntity> findFirstBySagaIdAndTypeOrderByCreatedAtAscMessageIdAsc(UUID sagaId, String type);
    List<MarketOutboxEntity> findByTypeAndOutboxStatusOrderByCreatedAtAscMessageIdAsc(String type, OutboxStatus status);
}
