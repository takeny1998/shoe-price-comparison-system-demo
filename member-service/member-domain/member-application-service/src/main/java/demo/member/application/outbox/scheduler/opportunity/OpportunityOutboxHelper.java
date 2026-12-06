package demo.member.application.outbox.scheduler.opportunity;

import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.outbox.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboxHelper {
    private final OpportunityOutboxRepository repository;

    public List<Receipt> findByOutboxStatus(final OutboxStatus status) {
        return repository.findReceiptsByOutboxStatus(status);
    }

    public void updateOutboxMessage(final Receipt message, final OutboxStatus status) {
        repository.updateReceiptStatus(message.messageId(), status);
    }
}
