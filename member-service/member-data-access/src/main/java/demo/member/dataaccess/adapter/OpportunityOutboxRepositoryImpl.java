package demo.member.dataaccess.adapter;

import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository;
import demo.member.dataaccess.adapter.MemberMemoryTransaction.CandidateKey;
import demo.member.dataaccess.mapper.OpportunityOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityOutboxRepositoryImpl implements OpportunityOutboxRepository {
    private final MemberMemoryTransaction transaction;
    private final OpportunityOutboxDataAccessMapper mapper = new OpportunityOutboxDataAccessMapper();

    @Override
    public Optional<OpportunityOutboxMessage> findReceipt(final CreationRequest request) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().receipts().get(new CandidateKey(request.memberId(), request.profitId(), request.flowId())))
                    .filter(snapshot -> snapshot.type().equals(OpportunityOutboxMessage.PROFITABILITY_NOTIFICATION_FLOW_NAME))
                    .map(mapper::toDomain);
        }
    }

    @Override
    public void saveReceipt(final OpportunityOutboxMessage receipt) {
        synchronized (transaction) {
            transaction.state().receipts().put(new CandidateKey(receipt.payload().memberId(), receipt.payload().profitId(), receipt.flowId()), mapper.toSnapshot(receipt));
            transaction.state().pendingReceipts().save(receipt.messageId(), mapper.toSnapshot(receipt));
        }
    }

    @Override
    public void queueReceipt(final OpportunityOutboxMessage receipt) {
        synchronized (transaction) {
            transaction.state().pendingReceipts().queue(receipt.messageId(), mapper.toSnapshot(receipt));
        }
    }

    @Override
    public List<OpportunityOutboxMessage> findReceiptsByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingReceipts().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(OpportunityOutboxMessage.PROFITABILITY_NOTIFICATION_FLOW_NAME))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateReceiptStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pendingReceipts().updateStatus(messageId, status);
        }
    }
}
