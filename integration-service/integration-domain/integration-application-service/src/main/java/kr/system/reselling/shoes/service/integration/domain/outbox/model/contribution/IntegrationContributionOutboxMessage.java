package kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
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
public class IntegrationContributionOutboxMessage {

    private @NonNull UUID id;

    private @NonNull UUID sagaId;

    private @NonNull Instant createdAt;

    @Setter
    private @Nullable Instant processedAt;

    private @NonNull String type;

    private @NonNull String payload;

    @Setter
    private @NonNull SagaStatus sagaStatus;

    @Setter
    private @NonNull IntegrationStatus integrationStatus;

    @Setter
    private @NonNull OutboxStatus outboxStatus;

    private int version;

}
