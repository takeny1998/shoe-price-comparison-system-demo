package demo.product.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.Transmission;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import java.util.Optional;
import java.util.UUID;

public interface ProductProfitCalculationResponseMessagePublisher {
    void publish(Transmission<ProfitResponse> message, BiConsumer<Transmission<?>, OutboxStatus> callback);
}
