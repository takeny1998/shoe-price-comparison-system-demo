package demo.member.application.ports.output;

import demo.common.domain.MemberId;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.domain.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MemberReceiptOutbox {
    Optional<Receipt> findReceipt(NotificationCreationRequest request);

    void saveReceipt(Receipt receipt);

    void queueReceipt(Receipt receipt);

    List<Receipt> pendingReceipts();

    void markReceiptPublished(UUID messageId);

    record Receipt(UUID messageId, UUID flowId, UUID sagaId, UUID profitId,
                   MemberId memberId, UUID notificationId, Notification.Status status) {}
}
