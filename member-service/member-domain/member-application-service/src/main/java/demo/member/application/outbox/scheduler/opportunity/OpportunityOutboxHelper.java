package demo.member.application.outbox.scheduler.opportunity;

import demo.member.application.outbox.model.opportunity.OpportunityPayload;
import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboxHelper {
    private final OpportunityOutboxRepository repository;

    public List<OpportunityOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findReceiptsByOutboxStatus(status);
    }

    public void updateOutboxMessage(final OpportunityOutboxMessage message, final OutboxStatus status) {
        repository.updateReceiptStatus(message.messageId(), status);
    }

    public void saveOpportunityOutboxMessage(final UUID flowId, final UUID sagaId, final OpportunityPayload payload) {
        repository.saveReceipt(new OpportunityOutboxMessage(UUID.randomUUID(), flowId, sagaId, payload));
    }

    public boolean replayReceipt(final CreationRequest candidate) {
        final Optional<OpportunityOutboxMessage> receipt = repository.findReceipt(candidate);
        receipt.ifPresent(repository::queueReceipt);
        return receipt.isPresent();
    }
}
