package demo.integration.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Contribution;
import java.util.UUID;

public interface IntegrationContributionRequestMessagePublisher {
    void publish(Transmission<Contribution> message, BiConsumer<Transmission<?>, OutboxStatus> callback);
}
