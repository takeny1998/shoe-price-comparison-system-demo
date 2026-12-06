package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ProfitResponse;
import java.util.function.BiConsumer;

public interface ProductProfitCalculationResponseMessagePublisher {
    void publish(ProductOutboxMessage<ProfitResponse> message, BiConsumer<ProductOutboxMessage<?>, OutboxStatus> callback);
}
