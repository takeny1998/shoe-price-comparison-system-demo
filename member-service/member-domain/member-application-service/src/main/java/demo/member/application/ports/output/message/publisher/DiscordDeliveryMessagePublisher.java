package demo.member.application.ports.output.message.publisher;

import demo.member.application.outbox.model.delivery.Delivery;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface DiscordDeliveryMessagePublisher {
    void publish(Delivery delivery, BiConsumer<Delivery, OutboxStatus> callback);
}
