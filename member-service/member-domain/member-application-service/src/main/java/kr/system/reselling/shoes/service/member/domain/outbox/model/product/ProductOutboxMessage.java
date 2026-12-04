package kr.system.reselling.shoes.service.member.domain.outbox.model.product;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class ProductOutboxMessage {
    private @NonNull UUID id;
    private @NonNull UUID sagaId;
    private @NonNull String type;
    private @NonNull UUID memberId;
    private @NonNull NotificationChannel channel;
    private @NonNull UUID flowId;
    private @NonNull String payload;
    @Setter private @NonNull ProfitCalculationStatus profitCalculationStatus;
    @Setter private @NonNull SagaStatus sagaStatus;
    @Setter private @NonNull OutboxStatus outboxStatus;
    private @NonNull Instant createdAt;
    @Setter private @Nullable Instant processedAt;
    private int version;
}
