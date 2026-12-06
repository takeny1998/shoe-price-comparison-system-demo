package demo.integration.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Release;
import java.util.UUID;

public interface ProfitReleaseRequestMessagePublisher {
    void publish(Transmission<Release> message, BiConsumer<Transmission<?>, OutboxStatus> callback);
}
