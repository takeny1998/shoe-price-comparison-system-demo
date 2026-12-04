package kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel;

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
@Builder
@AllArgsConstructor
public class SubscriptionChannelOutboxMessage {

    private @NonNull UUID id;
    private @NonNull UUID flowId;
    private @NonNull Instant createdAt;

    @Setter
    private @Nullable Instant processedAt;

    private @NonNull String type;
    private @NonNull String payload;

    @Setter
    private @NonNull OutboxStatus outboxStatus;

    private int version;
}
