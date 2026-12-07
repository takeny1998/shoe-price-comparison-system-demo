package demo.member.application.ports.output.repository;

import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpportunityOutboxRepository {
    Optional<OpportunityOutboxMessage> findReceipt(CreationRequest request);

    void saveReceipt(OpportunityOutboxMessage receipt);

    void queueReceipt(OpportunityOutboxMessage receipt);

    List<OpportunityOutboxMessage> findReceiptsByOutboxStatus(OutboxStatus status);

    void updateReceiptStatus(UUID messageId, OutboxStatus status);
}
