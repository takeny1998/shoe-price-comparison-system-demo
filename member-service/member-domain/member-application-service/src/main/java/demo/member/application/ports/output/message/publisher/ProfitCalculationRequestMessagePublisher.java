package demo.member.application.ports.output.message.publisher;

import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;

public interface ProfitCalculationRequestMessagePublisher {
    void publish(CalculationRequest request);
}
