package demo.integration.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;

public interface IntegrationCreateResponseMessagePublisher {
    void publish(CreationResponse response, BiConsumer<CreationResponse, OutboxStatus> callback);
}
