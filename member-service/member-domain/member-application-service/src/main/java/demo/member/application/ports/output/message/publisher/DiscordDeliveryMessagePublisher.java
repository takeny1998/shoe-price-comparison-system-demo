package demo.member.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;

public interface DiscordDeliveryMessagePublisher {
    void publish(Delivery delivery, BiConsumer<Delivery, OutboxStatus> callback);
}
