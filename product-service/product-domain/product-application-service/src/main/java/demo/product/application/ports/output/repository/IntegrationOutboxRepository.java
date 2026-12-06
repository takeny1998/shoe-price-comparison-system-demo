package demo.product.application.ports.output.repository;

import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ApprovalResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.IntegrationRequest;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {
    void saveIntegrationRequest(IntegrationRequest request);

    Optional<Transmission<?>> findApprovalResponse(UUID sagaId, boolean cancellation);

    void saveApprovalResponse(ApprovalResponse response);

    void queue(Transmission<?> transmission);
}
