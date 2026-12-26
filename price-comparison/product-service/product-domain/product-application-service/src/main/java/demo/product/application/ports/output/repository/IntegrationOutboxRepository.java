package demo.product.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.IntegrationRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {
    void saveIntegrationRequest(IntegrationOutboxMessage<IntegrationRequest> transmission);

    Optional<IntegrationOutboxMessage<?>> findApprovalResponse(UUID sagaId, boolean cancellation);

    void saveApprovalResponse(IntegrationOutboxMessage<ApprovalResponse> transmission);

    void queue(IntegrationOutboxMessage<?> transmission);

    List<IntegrationOutboxMessage<?>> findByTypeAndStatus(IntegrationOutboxMessage.Type type, OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
