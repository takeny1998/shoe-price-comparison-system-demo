package kr.system.reselling.shoes.service.integration.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ObservationOutboxRepository {

    @NonNull ObservationOutboxMessage save(@NonNull ObservationOutboxMessage message);

    Optional<ObservationOutboxMessage> findByTypeAndSagaIdAndSagaStatusIn(@NonNull String type, @NonNull UUID sagaId, SagaStatus @NonNull ... sagaStatuses);

    Optional<List<ObservationOutboxMessage>> findByTypeAndOutboxStatusAndSagaStatusIn(@NonNull String type, @NonNull OutboxStatus outboxStatus, SagaStatus @NonNull ... sagaStatuses);

    Optional<List<ObservationOutboxMessage>> findByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);

    Optional<ObservationOutboxMessage> findByTypeAndFlowIdAndOutboxStatus(@NonNull String type, @NonNull UUID flowId, @NonNull OutboxStatus outboxStatus);

    void deleteByTypeAndOutboxStatusAndSagaStatusIn(
            @NonNull String type, @NonNull OutboxStatus outboxStatus, SagaStatus @NonNull ... sagaStatuses
    );

    void deleteByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);
}
