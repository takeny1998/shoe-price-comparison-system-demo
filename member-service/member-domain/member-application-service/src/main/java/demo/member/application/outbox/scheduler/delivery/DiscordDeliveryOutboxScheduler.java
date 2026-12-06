package demo.member.application.outbox.scheduler.delivery;

import demo.member.application.outbox.model.delivery.Delivery;
import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.member.application.ports.output.message.publisher.DiscordDeliveryMessagePublisher;
import demo.outbox.OutboxScheduler;
import demo.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DiscordDeliveryOutboxScheduler implements OutboxScheduler {
    private final DeliveryOutboxHelper deliveries;
    private final DiscordDeliveryMessagePublisher publisher;

    @Override
    public void processOutboxMessage() {
        for (final Delivery delivery : deliveries.findByOutboxStatus(OutboxStatus.STARTED)) {
            publisher.publish(delivery, deliveries::updateOutboxMessage);
        }
    }
}
