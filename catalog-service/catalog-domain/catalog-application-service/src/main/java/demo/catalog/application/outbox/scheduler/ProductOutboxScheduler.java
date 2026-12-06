package demo.catalog.application.outbox.scheduler;

import demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.outbox.OutboxStatus;
import demo.outbox.OutboxScheduler;
import demo.catalog.application.ports.output.message.publisher.ProductReintegrationRequestPublisher;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository;
import demo.catalog.application.ports.output.repository.ProductOutboxRepository.InterpretationRequest;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxScheduler implements OutboxScheduler {
    private final ProductOutboxHelper store;
    private final ProductReintegrationRequestPublisher messagePublisher;

    @Override
    public void processOutboxMessage() {
        for (final InterpretationRequest message : store.findByOutboxStatus(OutboxStatus.STARTED)) {
            messagePublisher.publish(message, store::updateOutboxMessage);
        }
    }
}
