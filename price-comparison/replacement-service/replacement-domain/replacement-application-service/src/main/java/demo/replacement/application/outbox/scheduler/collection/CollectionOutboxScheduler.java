package demo.replacement.application.outbox.scheduler.collection;

import demo.replacement.application.ports.output.message.publisher.CollectionRequestMessagePublisher;
import demo.outbox.OutboxScheduler;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CollectionOutboxScheduler implements OutboxScheduler {
    private final CollectionOutboxHelper outbox;
    private final CollectionRequestMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        outbox.findReadyApprovals().forEach(message -> publisher.publish(message, outbox::updateOutboxMessage));
    }
}
