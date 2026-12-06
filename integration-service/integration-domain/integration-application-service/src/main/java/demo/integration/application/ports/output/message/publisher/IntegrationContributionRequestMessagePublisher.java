package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Contribution;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface IntegrationContributionRequestMessagePublisher {
    void publish(IntegrationRequestOutboxMessage<Contribution> message, BiConsumer<IntegrationRequestOutboxMessage<?>, OutboxStatus> callback);
}
