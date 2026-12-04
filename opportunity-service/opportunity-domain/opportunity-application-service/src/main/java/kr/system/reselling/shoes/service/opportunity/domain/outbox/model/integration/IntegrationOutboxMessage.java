package kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class IntegrationOutboxMessage {

    private @NonNull UUID id;

    private @NonNull UUID sagaId;

    private @NonNull Instant createdAt;

    private Instant processedAt;

    private @NonNull String type;

    private @NonNull String payload;

    private @NonNull ContributionStatus contributionStatus;

    @Setter
    private @NonNull OutboxStatus outboxStatus;

    private int version;

}
