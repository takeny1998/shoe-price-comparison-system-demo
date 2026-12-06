package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface IntegrationCreateResponseMessagePublisher {
    void publish(CreationResponse response, BiConsumer<CreationResponse, OutboxStatus> callback);
}
