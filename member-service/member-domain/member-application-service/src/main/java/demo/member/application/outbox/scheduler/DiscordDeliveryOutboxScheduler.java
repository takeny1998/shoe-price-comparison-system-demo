package demo.member.application.outbox.scheduler;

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
public final class DiscordDeliveryOutboxScheduler {
    private final DeliveryOutboxRepository deliveries;
    private final DiscordDeliveryMessagePublisher publisher;
    private final Map<UUID, DeliveryFailure> failures = new LinkedHashMap<>();

    public int deliverPending() {
        int completed = 0;
        for (final Delivery delivery : deliveries.pendingDeliveries()) {
            final boolean sent;
            try {
                sent = publisher.publish(delivery);
            } catch (final RuntimeException failure) {
                failures.put(delivery.messageId(), new DeliveryFailure(delivery.messageId(), delivery.memberId(), failure));
                continue;
            }
            if (sent) {
                deliveries.markDeliveryCompleted(delivery.messageId());
                failures.remove(delivery.messageId());
                completed++;
            }
        }
        return completed;
    }

    public List<DeliveryFailure> failures() {
        return List.copyOf(failures.values());
    }

    public record DeliveryFailure(UUID messageId, MemberId memberId, RuntimeException cause) {}
}
