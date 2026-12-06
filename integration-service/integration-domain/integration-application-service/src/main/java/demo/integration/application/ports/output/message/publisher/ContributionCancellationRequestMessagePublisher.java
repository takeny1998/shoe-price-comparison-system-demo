package demo.integration.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Cancellation;
import java.util.UUID;

public interface ContributionCancellationRequestMessagePublisher {
    void publish(Transmission<Cancellation> message, BiConsumer<Transmission<?>, OutboxStatus> callback);
}
