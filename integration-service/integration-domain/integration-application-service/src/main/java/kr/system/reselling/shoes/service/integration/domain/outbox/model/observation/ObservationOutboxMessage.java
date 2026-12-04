package kr.system.reselling.shoes.service.integration.domain.outbox.model.observation;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class ObservationOutboxMessage {

    private @NonNull UUID id;

    private @Nullable UUID sagaId;

    private @Nullable UUID flowId;

    private @NonNull Instant createdAt;

    @Setter
    private @Nullable Instant processedAt;

    private @NonNull String type;

    private @NonNull String payload;

    @Setter
    private @Nullable SagaStatus sagaStatus;

    @Setter
    private @NonNull IntegrationStatus integrationStatus;

    @Setter
    private @NonNull OutboxStatus outboxStatus;

    private int version;

}
