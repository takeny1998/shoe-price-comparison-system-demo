package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.IntegrationRequest;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationRequestMessagePublisher {
    void publish(Transmission<IntegrationRequest> message, BiConsumer<Transmission<?>, OutboxStatus> callback);
}
