package demo.member.messaging.publisher.memory;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.output.message.publisher.DiscordDeliveryMessagePublisher;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DiscordDeliveryMemoryPublisher implements DiscordDeliveryMessagePublisher {
    private final Predicate<Delivery> transport;

    private final Map<UUID, DeliveryFailure> failures = new LinkedHashMap<>();

    @Override
    public void publish(final Delivery delivery, final BiConsumer<Delivery, OutboxStatus> callback) {
        final boolean sent;
        try {
            sent = transport.test(delivery);
        } catch (final RuntimeException failure) {
            failures.put(delivery.messageId(), new DeliveryFailure(delivery.messageId(), delivery.memberId(), failure));
            return;
        }
        if (sent) {
            callback.accept(delivery, OutboxStatus.COMPLETED);
            failures.remove(delivery.messageId());
        }
    }

    public List<DeliveryFailure> failures() {
        return List.copyOf(failures.values());
    }

    public record DeliveryFailure(UUID messageId, MemberId memberId, RuntimeException cause) {}
}
