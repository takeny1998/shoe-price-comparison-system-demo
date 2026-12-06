package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Approval;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProductApprovalRequestMessagePublisher {
    void publish(IntegrationRequestOutboxMessage<Approval> message, BiConsumer<IntegrationRequestOutboxMessage<?>, OutboxStatus> callback);
}
