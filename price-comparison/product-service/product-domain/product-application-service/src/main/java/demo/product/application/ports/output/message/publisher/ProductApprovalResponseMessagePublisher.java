package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import java.util.function.BiConsumer;

public interface ProductApprovalResponseMessagePublisher {
    void publish(IntegrationOutboxMessage<ApprovalResponse> message, BiConsumer<IntegrationOutboxMessage<?>, OutboxStatus> callback);
}
