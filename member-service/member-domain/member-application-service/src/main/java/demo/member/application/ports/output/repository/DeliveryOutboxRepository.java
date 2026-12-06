package demo.member.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import java.util.List;
import java.util.UUID;

public interface DeliveryOutboxRepository {
    void saveDelivery(Delivery delivery);

    List<Delivery> findDeliveriesByOutboxStatus(OutboxStatus status);

    void updateDeliveryStatus(UUID messageId, OutboxStatus status);

    boolean deliveryCompleted(UUID messageId);

    record Delivery(UUID messageId, UUID notificationId, MemberId memberId, Money profit) {}
}
