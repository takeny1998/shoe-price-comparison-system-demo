package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.IntegrationRequest;
import java.util.function.BiConsumer;

public interface IntegrationRequestMessagePublisher {
    void publish(IntegrationOutboxMessage<IntegrationRequest> message, BiConsumer<IntegrationOutboxMessage<?>, OutboxStatus> callback);
}
