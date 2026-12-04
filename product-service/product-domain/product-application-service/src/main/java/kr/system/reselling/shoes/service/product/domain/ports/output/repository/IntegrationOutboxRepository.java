package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {

    @NonNull IntegrationOutboxMessage save(@NonNull IntegrationOutboxMessage message);

    @NonNull List<IntegrationOutboxMessage> saveAll(@NonNull List<IntegrationOutboxMessage> messages);

    void deleteByTypeOutboxStatus(@NonNull String integrationSagaName, @NonNull OutboxStatus outboxStatus);

    Optional<List<IntegrationOutboxMessage>> findByTypeOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);

    @NonNull Optional<IntegrationOutboxMessage> findByTypeAndSagaIdAndApprovalStatusAndOutboxStatus(
            @NonNull String type, @NonNull UUID sagaId, @NonNull IntegrationApprovalStatus approvalStatus, @NonNull OutboxStatus outboxStatus
    );
}
