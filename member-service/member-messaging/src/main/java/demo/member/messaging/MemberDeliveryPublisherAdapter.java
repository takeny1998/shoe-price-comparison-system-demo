package demo.member.messaging;

import demo.member.application.ports.output.MemberNotificationStore;
import demo.member.application.ports.output.MemberNotificationStore.Delivery;
import java.util.function.Predicate;

public final class MemberDeliveryPublisherAdapter {
    private final MemberNotificationStore store;
    private final Predicate<Delivery> send;

    public MemberDeliveryPublisherAdapter(final MemberNotificationStore store, final Predicate<Delivery> send) {
        this.store = store;
        this.send = send;
    }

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
