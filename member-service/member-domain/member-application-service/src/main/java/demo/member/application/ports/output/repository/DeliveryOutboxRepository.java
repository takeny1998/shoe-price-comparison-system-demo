package demo.member.application.ports.output.repository;

import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;

public interface DeliveryOutboxRepository {
    void saveDelivery(DeliveryOutboxMessage delivery);

    List<DeliveryOutboxMessage> findDeliveriesByOutboxStatus(OutboxStatus status);

    void updateDeliveryStatus(UUID messageId, OutboxStatus status);

    boolean deliveryCompleted(UUID messageId);
}
