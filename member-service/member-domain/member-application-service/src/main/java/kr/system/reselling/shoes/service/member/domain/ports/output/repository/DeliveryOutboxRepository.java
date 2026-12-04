package kr.system.reselling.shoes.service.member.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.delivery.DeliveryOutboxMessage;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.List;
import java.util.Optional;

public interface DeliveryOutboxRepository {
    @NonNull DeliveryOutboxMessage save(@NonNull DeliveryOutboxMessage message);
    Optional<List<DeliveryOutboxMessage>> findByTypeAndChannelAndOutboxStatus(
            @NonNull String type, @NonNull NotificationChannel channel, @NonNull OutboxStatus status);
    void deleteByTypeAndChannelAndOutboxStatus(
            @NonNull String type, @NonNull NotificationChannel channel, @NonNull OutboxStatus status);
}
