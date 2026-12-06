package demo.member.application.ports.output.message.publisher;

import demo.member.application.outbox.model.product.CalculationRequest;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProfitCalculationRequestMessagePublisher {
    void publish(CalculationRequest request, BiConsumer<CalculationRequest, OutboxStatus> callback);
}
