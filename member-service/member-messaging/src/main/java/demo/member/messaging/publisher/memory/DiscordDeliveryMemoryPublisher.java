package demo.member.messaging.publisher.memory;

import demo.member.application.ports.output.message.publisher.DiscordDeliveryMessagePublisher;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import java.util.function.Predicate;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DiscordDeliveryMemoryPublisher implements DiscordDeliveryMessagePublisher {
    private final Predicate<Delivery> transport;

    @Override
    public boolean publish(final Delivery delivery) {
        return transport.test(delivery);
    }
}
