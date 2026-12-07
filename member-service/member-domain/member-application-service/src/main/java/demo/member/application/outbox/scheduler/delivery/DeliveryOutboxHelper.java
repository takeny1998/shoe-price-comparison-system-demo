package demo.member.application.outbox.scheduler.delivery;

import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DeliveryOutboxHelper {
    private final DeliveryOutboxRepository repository;

    public List<DeliveryOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findDeliveriesByOutboxStatus(status);
    }

    public void updateOutboxMessage(final DeliveryOutboxMessage message, final OutboxStatus status) {
        repository.updateDeliveryStatus(message.messageId(), status);
    }

    public void saveDiscordDelivery(final DiscordDeliveryPayload payload) {
        repository.saveDelivery(new DeliveryOutboxMessage(UUID.randomUUID(), payload));
    }
}
