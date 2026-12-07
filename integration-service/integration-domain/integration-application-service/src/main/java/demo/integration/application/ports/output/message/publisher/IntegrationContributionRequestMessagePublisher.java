package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface IntegrationContributionRequestMessagePublisher {
    void publish(IntegrationContributionOutboxMessage message, BiConsumer<IntegrationContributionOutboxMessage, OutboxStatus> callback);
}
