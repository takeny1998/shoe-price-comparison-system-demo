package demo.member.application.ports.output.message.publisher;

import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProfitCalculationRequestMessagePublisher {
    void publish(ProductOutboxMessage request, BiConsumer<ProductOutboxMessage, OutboxStatus> callback);
}
