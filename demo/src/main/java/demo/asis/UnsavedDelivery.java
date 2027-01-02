package demo.asis;

import demo.notification.application.ports.output.message.publisher.DeliveryMessagePublisher;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote.Calculated;

import lombok.RequiredArgsConstructor;

import java.util.List;

/** 보낼 알림을 저장하지 않고 바로 보낸다. 전송에 실패하면 다시 보낼 알림을 알 수 없다. */
@RequiredArgsConstructor
public final class UnsavedDelivery {
    private final DeliveryMessagePublisher publisher;

    private List<Calculated> calculated = List.of();

    public void calculated(final List<Calculated> quotes) {
        calculated = quotes;
    }

    public List<Key> send() {
        final List<Calculated> sending = calculated;
        calculated = List.of();
        return sending.stream().filter(publisher::send).map(Calculated::key).toList();
    }
}
