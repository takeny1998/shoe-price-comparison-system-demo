package demo.member.dataaccess.adapter;

import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.member.dataaccess.adapter.MemberMemoryTransaction.CandidateKey;
import demo.member.dataaccess.mapper.ProductOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxRepositoryImpl implements ProductOutboxRepository {
    private final MemberMemoryTransaction transaction;
    private final ProductOutboxDataAccessMapper mapper = new ProductOutboxDataAccessMapper();

    @Override
    public boolean hasStarted(final CreationRequest request) {
        synchronized (transaction) {
            return transaction.state().candidateSagas().containsKey(new CandidateKey(request.memberId(), request.profitId(), request.flowId()));
        }
    }

    @Override
    public void start(final ProductOutboxMessage request) {
        synchronized (transaction) {
            final ProductEventPayload candidate = request.payload();
            transaction.state().candidateSagas().put(new CandidateKey(candidate.memberId(), candidate.profitId(), candidate.flowId()), request.sagaId());
            transaction.state().pendingCalculations().save(request.messageId(), mapper.toSnapshot(request));
        }
    }

    @Override
    public Optional<ProductOutboxMessage> findBySagaIdAndSagaStatus(final UUID sagaId, final SagaStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingCalculations().findAll().stream()
                    .filter(snapshot -> snapshot.type().equals(ProductOutboxMessage.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                    .filter(snapshot -> snapshot.sagaId().equals(sagaId) && snapshot.sagaStatus() == status)
                    .map(mapper::toDomain)
                    .findFirst();
        }
    }

    @Override
    public void saveSaga(final ProductOutboxMessage calculation) {
        synchronized (transaction) {
            transaction.state().pendingCalculations().replaceMessage(calculation.messageId(), mapper.toSnapshot(calculation));
        }
    }

    @Override
    public List<ProductOutboxMessage> findCalculationsByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingCalculations().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(ProductOutboxMessage.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateCalculationStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pendingCalculations().updateStatus(messageId, status);
        }
    }
}
