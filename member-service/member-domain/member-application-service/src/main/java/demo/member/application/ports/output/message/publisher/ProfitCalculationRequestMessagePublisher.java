package demo.member.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;

public interface ProfitCalculationRequestMessagePublisher {
    void publish(CalculationRequest request, BiConsumer<CalculationRequest, OutboxStatus> callback);
}
