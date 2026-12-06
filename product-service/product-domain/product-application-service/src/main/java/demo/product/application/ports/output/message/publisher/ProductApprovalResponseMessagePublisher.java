package demo.product.application.ports.output.message.publisher;

import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ApprovalResponse;
import java.util.Optional;
import java.util.UUID;

public interface ProductApprovalResponseMessagePublisher {
    void publish(UUID messageId, UUID flowId, Optional<UUID> sagaId, ApprovalResponse payload);
}
