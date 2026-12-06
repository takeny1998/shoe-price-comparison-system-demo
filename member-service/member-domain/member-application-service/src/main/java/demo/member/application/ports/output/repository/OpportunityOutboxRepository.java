package demo.member.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.member.domain.valueobject.NotificationStatus;

import demo.common.domain.valueobject.MemberId;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.domain.entity.Notification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpportunityOutboxRepository {
    Optional<Receipt> findReceipt(CreationRequest request);

    void saveReceipt(Receipt receipt);

    void queueReceipt(Receipt receipt);

    List<Receipt> findReceiptsByOutboxStatus(OutboxStatus status);

    void updateReceiptStatus(UUID messageId, OutboxStatus status);

    record Receipt(UUID messageId, UUID flowId, UUID sagaId, UUID profitId,
                   MemberId memberId, UUID notificationId, NotificationStatus status) {}
}
