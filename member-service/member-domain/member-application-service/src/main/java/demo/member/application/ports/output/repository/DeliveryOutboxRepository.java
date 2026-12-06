package demo.member.application.ports.output.repository;

import demo.member.application.outbox.model.delivery.Delivery;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;

public interface DeliveryOutboxRepository {
    void saveDelivery(Delivery delivery);

    List<Delivery> findDeliveriesByOutboxStatus(OutboxStatus status);

    void updateDeliveryStatus(UUID messageId, OutboxStatus status);

    boolean deliveryCompleted(UUID messageId);
}
