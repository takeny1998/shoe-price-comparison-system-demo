package demo.member.application.outbox.scheduler.delivery;

import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.outbox.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DeliveryOutboxHelper {
    private final DeliveryOutboxRepository repository;

    public List<Delivery> findByOutboxStatus(final OutboxStatus status) {
        return repository.findDeliveriesByOutboxStatus(status);
    }

    public void updateOutboxMessage(final Delivery message, final OutboxStatus status) {
        repository.updateDeliveryStatus(message.messageId(), status);
    }
}
