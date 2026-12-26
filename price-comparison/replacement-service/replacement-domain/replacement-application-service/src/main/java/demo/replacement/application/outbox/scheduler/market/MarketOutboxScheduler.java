package demo.replacement.application.outbox.scheduler.market;

import demo.replacement.application.ports.output.message.publisher.MarketRequestMessagePublisher;
import demo.outbox.OutboxScheduler;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class MarketOutboxScheduler implements OutboxScheduler {
    private final MarketOutboxHelper outbox;
    private final MarketRequestMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        outbox.findReadyUpdates().forEach(message -> publisher.publish(message, outbox::updateOutboxMessage));
        outbox.findReadyCancellations().forEach(message -> publisher.publish(message, outbox::updateOutboxMessage));
        outbox.findReadyConfirms().forEach(message -> publisher.publish(message, outbox::updateOutboxMessage));
    }
}
