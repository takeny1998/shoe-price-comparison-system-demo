package demo.opportunity.application.ports.output.message.publisher;

import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ContributionResponseMessagePublisher {
    void publish(IntegrationOutboxMessage response, BiConsumer<IntegrationOutboxMessage, OutboxStatus> callback);
}
