package kr.system.reselling.shoes.service.integration.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationContributionOutboxRepository {

    @NonNull IntegrationContributionOutboxMessage save(@NonNull IntegrationContributionOutboxMessage message);

    Optional<IntegrationContributionOutboxMessage> findBySagaIdAndSagaStatus(@NonNull UUID sagaId, SagaStatus @NonNull ... sagaStatuses);

    Optional<List<IntegrationContributionOutboxMessage>> findByOutboxStatusAndSagaStatus(@NonNull OutboxStatus outboxStatus, SagaStatus @NonNull ... sagaStatuses);

    void deleteByOutboxStatusAndSagaStatus(@NonNull OutboxStatus outboxStatus, SagaStatus @NonNull ... sagaStatuses);
}
