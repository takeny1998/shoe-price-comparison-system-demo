package demo.member.messaging;

import demo.common.domain.valueobject.MemberId;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import java.util.function.Predicate;

@RequiredArgsConstructor
public final class MemberDeliveryPublisherAdapter {
    private final DeliveryOutboxRepository store;
    private final Predicate<Delivery> send;
    private final Map<UUID, DeliveryFailure> failures = new LinkedHashMap<>();

    public int deliverPending() {
        int completed = 0;
        for (final Delivery delivery : store.pendingDeliveries()) {
            final boolean sent;
            try {
                sent = send.test(delivery);
            } catch (final RuntimeException failure) {
                failures.put(delivery.messageId(), new DeliveryFailure(delivery.messageId(), delivery.memberId(), failure));
                continue;
            }
            if (sent) {
                store.markDeliveryCompleted(delivery.messageId());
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
