package demo.member.dataaccess.adapter;

import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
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
    private final ProductOutboxDataAccessMapper mapper;

    @Override
    public boolean hasStarted(final CreationRequest request) {
        return transaction.state().candidateSagas().containsKey(new CandidateKey(request.memberId(), request.profitId(), request.flowId()));
    }

    @Override
    public void start(final ProductOutboxMessage request) {
        final MemberMemoryTransaction.State state = transaction.writableState();
        final ProductEventPayload candidate = request.payload();
        state.candidateSagas().put(new CandidateKey(candidate.memberId(), candidate.profitId(), candidate.flowId()), request.sagaId());
        state.pendingCalculations().save(request.messageId(), mapper.toEntity(request));
    }

    @Override
    public Optional<ProductOutboxMessage> findBySagaIdAndSagaStatus(final UUID sagaId, final SagaStatus status) {
        return transaction.state().pendingCalculations().findAll().stream()
                .filter(entity -> entity.type().equals(ProductOutboxMessage.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                .filter(entity -> entity.sagaId().equals(sagaId) && entity.sagaStatus() == status)
                .map(mapper::toDomain)
                .findFirst();
    }

    @Override
    public void saveSaga(final ProductOutboxMessage calculation) {
        transaction.writableState().pendingCalculations().replaceMessage(calculation.messageId(), mapper.toEntity(calculation));
    }

    @Override
    public List<ProductOutboxMessage> findCalculationsByOutboxStatus(final OutboxStatus status) {
        return transaction.state().pendingCalculations().findByStatus(status).stream()
                .filter(entity -> entity.type().equals(ProductOutboxMessage.MEMBER_PROFIT_CALCULATION_SAGA_NAME))
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void updateCalculationStatus(final UUID messageId, final OutboxStatus status) {
        transaction.writableState().pendingCalculations().updateStatus(messageId, status);
    }
}
