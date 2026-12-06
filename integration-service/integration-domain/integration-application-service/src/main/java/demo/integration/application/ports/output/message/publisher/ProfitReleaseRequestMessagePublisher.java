package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Release;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProfitReleaseRequestMessagePublisher {
    void publish(IntegrationRequestOutboxMessage<Release> message, BiConsumer<IntegrationRequestOutboxMessage<?>, OutboxStatus> callback);
}
