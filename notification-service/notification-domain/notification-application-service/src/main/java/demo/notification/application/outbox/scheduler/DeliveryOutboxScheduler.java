package demo.notification.application.outbox.scheduler;

import demo.notification.application.ports.input.service.PendingDeliveries;
import demo.notification.application.ports.output.message.publisher.DeliveryPublisher;
import demo.notification.application.ports.output.repository.DeliveryOutbox;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote.Calculated;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public final class DeliveryOutboxScheduler implements PendingDeliveries {
    private final DeliveryOutbox deliveries;

    private final DeliveryPublisher publisher;

    public DeliveryOutboxScheduler(DeliveryOutbox deliveries, DeliveryPublisher publisher) {
        this.deliveries = deliveries;
        this.publisher = publisher;
    }

    @Override
    public List<Key> deliverPending() {
        ArrayList<Key> sent = new ArrayList<Key>();
        for (Calculated quote : deliveries.pending()) {
            boolean delivered;
            try {
                delivered = publisher.send(quote);
            } catch (RuntimeException failure) {
                System.getLogger(DeliveryOutboxScheduler.class.getName()).log(
                        System.Logger.Level.WARNING, "전송 중단으로 해당 알림을 대기 상태에 유지합니다.", failure);
                continue;
            }

            if (delivered) {
                deliveries.complete(quote.key());
                sent.add(quote.key());
            }
        }

        return List.copyOf(sent);
    }
}
