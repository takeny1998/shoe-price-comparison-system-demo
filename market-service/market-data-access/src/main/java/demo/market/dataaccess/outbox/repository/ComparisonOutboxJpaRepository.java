package demo.market.dataaccess.outbox.repository;

import demo.market.dataaccess.outbox.entity.ComparisonOutboxEntity;
import demo.outbox.OutboxStatus;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComparisonOutboxJpaRepository extends JpaRepository<ComparisonOutboxEntity, UUID> {
    List<ComparisonOutboxEntity> findByOutboxStatus(OutboxStatus status);
}
