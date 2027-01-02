package demo.notification.application.outbox.scheduler;

import demo.notification.application.ports.output.message.publisher.DeliveryMessagePublisher;
import demo.notification.application.ports.output.repository.DeliveryOutboxRepository;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote.Calculated;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Component
public final class DeliveryOutboxScheduler {
    private final DeliveryOutboxRepository deliveries;

    private final DeliveryMessagePublisher publisher;

    public List<Key> deliverPending() {
        final List<Key> sent = new ArrayList<>();
        for (final Calculated quote : deliveries.pending()) {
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
