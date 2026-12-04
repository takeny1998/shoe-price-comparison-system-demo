package kr.system.reselling.shoes.service.opportunity.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface ProfitNotificationMessagePublisher {
    void publish(@NonNull NotificationOutboxMessage message,
                 @NonNull BiConsumer<NotificationOutboxMessage, OutboxStatus> outboxCallback);
}
