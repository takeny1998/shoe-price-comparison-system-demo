package demo.member.messaging;

import lombok.RequiredArgsConstructor;

import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberNotificationStore.Delivery;
import java.util.function.Predicate;

@RequiredArgsConstructor
public final class MemberDeliveryPublisherAdapter {
    private final MemberNotificationStore store;
    private final Predicate<Delivery> send;

    public int deliverPending() {
        int completed = 0;
        for (final Delivery delivery : store.pendingDeliveries()) {
            if (send.test(delivery)) {
                store.markDeliveryCompleted(delivery.messageId());
                completed++;
            }
        }
        return completed;
    }
}
