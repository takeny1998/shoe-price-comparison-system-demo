package demo.member.application.ports.output;

import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.domain.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberNotificationStore {
    boolean replayOrStarted(NotificationCreationRequest request);

    void start(CalculationRequest request);

    Optional<CalculationRequest> findStarted(UUID sagaId);

    void complete(CalculationRequest calculation, Notification notification, Receipt receipt, Optional<Delivery> delivery);

    List<CalculationRequest> pendingCalculations();

    void markCalculationPublished(UUID messageId);

    List<Receipt> pendingReceipts();

    void markReceiptPublished(UUID messageId);

    List<Delivery> pendingDeliveries();

    void markDeliveryCompleted(UUID messageId);

    boolean deliveryCompleted(UUID messageId);

    Optional<Notification> findNotification(MemberId memberId, UUID profitId);

    record CalculationRequest(UUID messageId, UUID sagaId, NotificationCreationRequest candidate, MembershipGrade grade) {}

    record Receipt(UUID messageId, UUID flowId, UUID sagaId, UUID profitId,
                   MemberId memberId, UUID notificationId, Notification.Status status) {}

    record Delivery(UUID messageId, UUID notificationId, MemberId memberId, Money profit) {}
}
