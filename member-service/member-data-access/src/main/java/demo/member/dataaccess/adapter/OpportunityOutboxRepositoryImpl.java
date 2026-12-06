package demo.member.dataaccess.adapter;

import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;
import demo.member.dataaccess.adapter.MemberMemoryTransaction.CandidateKey;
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
            return Optional.ofNullable(transaction.state.receipts().get(new CandidateKey(request.memberId(), request.profitId(), request.flowId())));
        }
    }

    @Override
    public void saveReceipt(final Receipt receipt) {
        synchronized (transaction) {
            transaction.state.receipts().put(new CandidateKey(receipt.memberId(), receipt.profitId(), receipt.flowId()), receipt);
            transaction.state.pendingReceipts().put(receipt.messageId(), receipt);
        }
    }

    @Override
    public void queueReceipt(final Receipt receipt) {
        synchronized (transaction) {
            transaction.state.pendingReceipts().putIfAbsent(receipt.messageId(), receipt);
        }
    }

    @Override
    public List<Receipt> pendingReceipts() {
        synchronized (transaction) {
            return List.copyOf(transaction.state.pendingReceipts().values());
        }
    }

    @Override
    public void markReceiptPublished(final UUID messageId) {
        synchronized (transaction) {
            transaction.state.pendingReceipts().remove(messageId);
        }
    }
}
