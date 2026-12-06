package demo.catalog.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;

public interface ProductReintegrationRequestPublisher {
    void publish(InterpretationRequest message, BiConsumer<InterpretationRequest, OutboxStatus> callback);
}
