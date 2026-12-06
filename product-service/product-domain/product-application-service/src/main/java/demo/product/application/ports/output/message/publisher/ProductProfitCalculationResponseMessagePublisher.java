package demo.product.application.ports.output.message.publisher;

import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import java.util.Optional;
import java.util.UUID;

public interface ProductProfitCalculationResponseMessagePublisher {
    void publish(UUID messageId, UUID flowId, Optional<UUID> sagaId, ProfitResponse payload);
}
