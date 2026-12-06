package demo.member.application.ports.output;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import java.util.List;
import java.util.UUID;

public interface MemberDeliveryOutbox {
    void saveDelivery(Delivery delivery);

    List<Delivery> pendingDeliveries();

    void markDeliveryCompleted(UUID messageId);

    boolean deliveryCompleted(UUID messageId);

    record Delivery(UUID messageId, UUID notificationId, MemberId memberId, Money profit) {}
}
