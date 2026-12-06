package demo.member.application.outbox.scheduler;

import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.outbox.OutboxStatus;
import demo.outbox.OutboxScheduler;
import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.output.message.publisher.DiscordDeliveryMessagePublisher;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
