package kr.system.reselling.shoes.service.member.domain.outbox.model.delivery;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class DeliveryOutboxMessage {
    private @NonNull UUID id;
    private @NonNull UUID notificationId;
    private @NonNull Instant createdAt;
    private @Nullable Instant processedAt;
    private @NonNull String type;
    private @NonNull NotificationChannel channel;
    private @NonNull String payload;
    private @NonNull OutboxStatus outboxStatus;
    private int version;
}
