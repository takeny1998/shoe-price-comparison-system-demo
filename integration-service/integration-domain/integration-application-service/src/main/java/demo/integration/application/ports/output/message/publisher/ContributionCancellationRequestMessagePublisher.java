package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Cancellation;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ContributionCancellationRequestMessagePublisher {
    void publish(IntegrationRequestOutboxMessage<Cancellation> message, BiConsumer<IntegrationRequestOutboxMessage<?>, OutboxStatus> callback);
}
