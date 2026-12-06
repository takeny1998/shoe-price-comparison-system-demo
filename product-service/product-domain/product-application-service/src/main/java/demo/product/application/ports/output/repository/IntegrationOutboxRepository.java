package demo.product.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.ProductOutboxMessage.IntegrationRequest;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {
    void saveIntegrationRequest(ProductOutboxMessage<IntegrationRequest> transmission);

    Optional<ProductOutboxMessage<?>> findApprovalResponse(UUID sagaId, boolean cancellation);

    void saveApprovalResponse(ProductOutboxMessage<ApprovalResponse> transmission);

    void queue(ProductOutboxMessage<?> transmission);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
