package demo.member.dataaccess.adapter;

import demo.member.application.outbox.model.product.CalculationRequest;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.dataaccess.adapter.MemberMemoryTransaction.CandidateKey;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxRepositoryImpl implements ProductOutboxRepository {
    private final MemberMemoryTransaction transaction;

    @Override
    public boolean hasStarted(final CreationRequest request) {
        synchronized (transaction) {
            return transaction.state().candidateSagas().containsKey(new CandidateKey(request.memberId(), request.profitId(), request.flowId()));
        }
    }

    @Override
    public void start(final CalculationRequest request) {
        synchronized (transaction) {
            final CreationRequest candidate = request.payload().candidate();
            transaction.state().candidateSagas().put(new CandidateKey(candidate.memberId(), candidate.profitId(), candidate.flowId()), request.sagaId());
            transaction.state().calculations().put(request.sagaId(), request);
            transaction.state().pendingCalculations().save(request.messageId(), request);
        }
    }

    @Override
    public Optional<CalculationRequest> findBySagaIdAndSagaStatus(final UUID sagaId, final SagaStatus status) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().calculations().get(sagaId))
                    .filter(calculation -> calculation.sagaStatus() == status);
        }
    }

    @Override
    public void saveSaga(final CalculationRequest calculation) {
        synchronized (transaction) {
            transaction.state().calculations().put(calculation.sagaId(), calculation);
        }
    }

    @Override
    public List<CalculationRequest> findCalculationsByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingCalculations().findByStatus(status);
        }
    }

    @Override
    public void updateCalculationStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pendingCalculations().updateStatus(messageId, status);
        }
    }
}
