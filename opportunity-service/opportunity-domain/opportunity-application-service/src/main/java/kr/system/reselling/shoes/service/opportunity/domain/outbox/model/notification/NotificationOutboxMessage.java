package kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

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
public class NotificationOutboxMessage {

    private @NonNull UUID id;
    private @NonNull UUID flowId;
    private @NonNull Instant createdAt;
    private @Nullable Instant processedAt;
    private @NonNull String type;
    private @NonNull String payload;
    private @NonNull OutboxStatus outboxStatus;
    private int version;
}
