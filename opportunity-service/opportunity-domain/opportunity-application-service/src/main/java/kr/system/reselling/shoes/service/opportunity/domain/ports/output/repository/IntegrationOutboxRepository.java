package kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {

    IntegrationOutboxMessage save(@NonNull IntegrationOutboxMessage message);

    Optional<IntegrationOutboxMessage> findBySagaIdAndContributionStatusInAndOutboxStatus(
            @NonNull UUID sagaId, @NonNull List<ContributionStatus> contributionStatuses, @NonNull OutboxStatus outboxStatus
    );

    Optional<List<IntegrationOutboxMessage>> findByOutboxStatus(@NonNull OutboxStatus outboxStatus);

    void deleteByOutboxStatus(@NonNull OutboxStatus outboxStatus);
}
