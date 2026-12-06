package demo.catalog.application.ports.output.message.publisher;

import demo.catalog.application.outbox.model.product.InterpretationRequest;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProductReintegrationRequestPublisher {
    void publish(InterpretationRequest message, BiConsumer<InterpretationRequest, OutboxStatus> callback);
}
