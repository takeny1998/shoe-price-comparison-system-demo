package kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.List;
import java.util.Optional;

public interface NotificationOutboxRepository {

    NotificationOutboxMessage save(@NonNull NotificationOutboxMessage message);

    Optional<List<NotificationOutboxMessage>> findByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);

    void deleteByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);
}
