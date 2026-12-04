package kr.system.reselling.shoes.service.product.domain.outbox.model.integration;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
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
public class IntegrationOutboxMessage {

    private @NonNull UUID id;

    private @Nullable UUID flowId;

    private @Nullable UUID sagaId;

    private @NonNull Instant createdAt;

    @Setter
    private @Nullable Instant processedAt;

    private @NonNull String type;

    @Setter
    private @NonNull String payload;

    @Setter
    private @Nullable IntegrationApprovalStatus integrationApprovalStatus;

    @Setter
    private @NonNull OutboxStatus outboxStatus;

    private int version;
}
