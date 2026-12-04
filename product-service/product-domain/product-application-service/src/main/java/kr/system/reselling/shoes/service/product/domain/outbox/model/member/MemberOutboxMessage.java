package kr.system.reselling.shoes.service.product.domain.outbox.model.member;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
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
public class MemberOutboxMessage {

    private @NonNull UUID id;
    private @NonNull UUID sagaId;
    private @NonNull String type;
    private @NonNull String payload;
    private @NonNull ProfitCalculationStatus profitCalculationStatus;
    @Setter
    private @NonNull OutboxStatus outboxStatus;
    private @NonNull Instant createdAt;
    @Setter
    private @Nullable Instant processedAt;
    private int version;
}
