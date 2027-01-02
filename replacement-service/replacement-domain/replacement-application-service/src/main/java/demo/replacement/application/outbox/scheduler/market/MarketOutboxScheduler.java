package demo.replacement.application.outbox.scheduler.market;

import demo.outbox.OutboxScheduler;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.ports.output.message.publisher.MarketRequestMessagePublisher;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class MarketOutboxScheduler implements OutboxScheduler {
    private final MarketOutboxHelper outbox;

    private final MarketRequestMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final MarketOutboxMessage message : outbox.findReadyUpdates()) {
            publisher.publish(message, outbox::updateOutboxStatus);
        }

        for (final MarketOutboxMessage message : outbox.findReadyCancellations()) {
            publisher.publish(message, outbox::updateOutboxStatus);
        }

        for (final MarketOutboxMessage message : outbox.findReadyConfirms()) {
            publisher.publish(message, outbox::updateOutboxStatus);
        }
    }
}
