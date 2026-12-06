package demo.product.application.ports.output.message.publisher;

import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.IntegrationRequest;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationRequestMessagePublisher {
    void publish(UUID messageId, UUID flowId, Optional<UUID> sagaId, IntegrationRequest payload);
}
