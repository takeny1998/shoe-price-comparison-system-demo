package demo.member.application.ports.output.repository;

import demo.member.application.outbox.model.opportunity.Receipt;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpportunityOutboxRepository {
    Optional<Receipt> findReceipt(CreationRequest request);

    void saveReceipt(Receipt receipt);

    void queueReceipt(Receipt receipt);

    List<Receipt> findReceiptsByOutboxStatus(OutboxStatus status);

    void updateReceiptStatus(UUID messageId, OutboxStatus status);
}
