package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.IntegrationCreatedPayload;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface IntegrationCreateResponseMessagePublisher {
    void publish(ObservationOutboxMessage<IntegrationCreatedPayload> response, BiConsumer<ObservationOutboxMessage<?>, OutboxStatus> callback);
}
