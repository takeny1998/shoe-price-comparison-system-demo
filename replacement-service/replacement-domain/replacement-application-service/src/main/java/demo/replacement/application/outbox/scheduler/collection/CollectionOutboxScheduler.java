package demo.replacement.application.outbox.scheduler.collection;

import demo.outbox.OutboxScheduler;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.ports.output.message.publisher.CollectionRequestMessagePublisher;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class CollectionOutboxScheduler implements OutboxScheduler {
    private final CollectionOutboxHelper outbox;

    private final CollectionRequestMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final CollectionOutboxMessage message : outbox.findReadyApprovals()) {
            publisher.publish(message, outbox::updateOutboxStatus);
        }
    }
}
