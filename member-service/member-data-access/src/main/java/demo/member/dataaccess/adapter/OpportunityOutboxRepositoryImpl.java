package demo.member.dataaccess.adapter;

import demo.member.application.outbox.model.opportunity.Receipt;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.dataaccess.adapter.MemberMemoryTransaction.CandidateKey;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboxRepositoryImpl implements OpportunityOutboxRepository {
    private final MemberMemoryTransaction transaction;

    @Override
    public Optional<Receipt> findReceipt(final CreationRequest request) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().receipts().get(new CandidateKey(request.memberId(), request.profitId(), request.flowId())));
        }
    }

    @Override
    public void saveReceipt(final Receipt receipt) {
        synchronized (transaction) {
            transaction.state().receipts().put(new CandidateKey(receipt.payload().memberId(), receipt.payload().profitId(), receipt.flowId()), receipt);
            transaction.state().pendingReceipts().save(receipt.messageId(), receipt);
        }
    }

    @Override
    public void queueReceipt(final Receipt receipt) {
        synchronized (transaction) {
            transaction.state().pendingReceipts().queue(receipt.messageId(), receipt);
        }
    }

    @Override
    public List<Receipt> findReceiptsByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingReceipts().findByStatus(status);
        }
    }

    @Override
    public void updateReceiptStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pendingReceipts().updateStatus(messageId, status);
        }
    }
}
