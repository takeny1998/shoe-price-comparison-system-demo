package demo.member.application.outbox.scheduler.delivery;

import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class DeliveryOutboxHelper {
    private final DeliveryOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<DeliveryOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findDeliveriesByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxMessage(final DeliveryOutboxMessage message, final OutboxStatus status) {
        repository.updateDeliveryStatus(message.messageId(), status);
    }

    @Transactional
    public void saveDiscordDelivery(final DiscordDeliveryPayload payload) {
        repository.saveDelivery(new DeliveryOutboxMessage(UUID.randomUUID(), payload));
    }
}
