package demo.catalog.application.outbox.scheduler;

import demo.catalog.application.ports.output.message.publisher.ProductReintegrationRequestPublisher;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxScheduler {
    private final ProductOutboxRepository store;
    private final ProductReintegrationRequestPublisher messagePublisher;

    public void publishPending() {
        for (final InterpretationRequest message : store.pendingInterpretations()) {
            messagePublisher.publish(message);
            store.markInterpretationPublished(message.messageId());
        }
    }
}
