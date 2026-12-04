package kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel.SubscriptionChannelOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface SubscriptionChannelMessagePublisher {
    void publish(@NonNull SubscriptionChannelOutboxMessage message,
                 @NonNull BiConsumer<SubscriptionChannelOutboxMessage, OutboxStatus> callback);
}
