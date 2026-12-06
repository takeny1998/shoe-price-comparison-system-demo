package demo.catalog.application.outbox.scheduler.product;

import demo.catalog.application.outbox.model.product.InterpretationRequest;
import demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.catalog.application.ports.output.message.publisher.ProductReintegrationRequestPublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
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
