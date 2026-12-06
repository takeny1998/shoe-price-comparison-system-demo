package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ApprovalResponse;
import java.util.function.BiConsumer;

public interface ProductApprovalResponseMessagePublisher {
    void publish(ProductOutboxMessage<ApprovalResponse> message, BiConsumer<ProductOutboxMessage<?>, OutboxStatus> callback);
}
