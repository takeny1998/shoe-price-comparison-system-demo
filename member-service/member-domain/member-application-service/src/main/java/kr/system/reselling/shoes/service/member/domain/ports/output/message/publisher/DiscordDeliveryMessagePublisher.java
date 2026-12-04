package kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.delivery.DeliveryOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface DiscordDeliveryMessagePublisher {
    void publish(@NonNull DeliveryOutboxMessage message,
                 @NonNull BiConsumer<DeliveryOutboxMessage, OutboxStatus> callback);
}
