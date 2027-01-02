package demo.market.dataaccess.outbox.repository;

import demo.market.dataaccess.outbox.entity.NotificationOutboxEntity;
import demo.outbox.OutboxStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationOutboxJpaRepository extends JpaRepository<NotificationOutboxEntity, UUID> {
    Optional<NotificationOutboxEntity> findByMessageIdAndOutboxStatus(UUID id, OutboxStatus status);

    List<NotificationOutboxEntity> findByOutboxStatusOrderByCreatedAtAscMessageIdAsc(OutboxStatus status);
}
