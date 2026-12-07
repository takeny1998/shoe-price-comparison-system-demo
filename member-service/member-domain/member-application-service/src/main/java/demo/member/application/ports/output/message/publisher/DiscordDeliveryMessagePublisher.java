package demo.member.application.ports.output.message.publisher;

import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface DiscordDeliveryMessagePublisher {
    void publish(DeliveryOutboxMessage delivery, BiConsumer<DeliveryOutboxMessage, OutboxStatus> callback);
}
