package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Release;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProfitReleaseRequestMessagePublisher {
    void publish(ObservationOutboxMessage<Release> message, BiConsumer<ObservationOutboxMessage<?>, OutboxStatus> callback);
}
