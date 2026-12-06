package demo.catalog.application.ports.output.message.publisher;

import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;

public interface ProductReintegrationRequestPublisher {
    void publish(InterpretationRequest message);
}
