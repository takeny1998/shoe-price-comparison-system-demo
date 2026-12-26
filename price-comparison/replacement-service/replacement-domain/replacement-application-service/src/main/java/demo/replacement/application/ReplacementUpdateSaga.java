package demo.replacement.application;

import demo.common.domain.valueobject.UpdateStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.event.ReplacementUpdatedEvent;
import demo.replacement.domain.event.ReplacementCancelledEvent;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.saga.SagaStatus;
import demo.saga.SagaStep;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementUpdateSaga implements SagaStep<UpdateResponse> {
    private final ReplacementRepository repository;
    private final MarketOutboxHelper market;
    private final CollectionOutboxHelper collection;
    private final ReplacementDomainService domain;
    private final ReplacementDataMapper mapper;
    private final ReplacementSagaHelper sagaHelper;

    @Override
    @Transactional
    public void process(final UpdateResponse response) {
        final MarketOutboxMessage saga = getUpdateSaga(response);
        if (saga.sagaStatus() != SagaStatus.STARTED) {
            final boolean applied = switch (saga.sagaStatus()) {
                case PROCESSING, SUCCEEDED, COMPENSATING -> true;
                case COMPENSATED -> collection.findSaga(response.sagaId()).isPresent();
                default -> false;
            };
            if (applied && Objects.equals(saga.updateId(), response.updateId())) {
                return;
            }
            throw new ReplacementDomainException("기존 시장 사가 결과와 변경 완료 응답이 일치하지 않습니다.");
        }
        final ReplacementUpdatedEvent event = domain.updateReplacement(sagaHelper.findReplacement(response.replacementId()));
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.PROCESSING, response.updateId());
        collection.saveApprovalOutboxMessage(mapper.toApproval(event), saga.flowId(), saga.sagaId(), event.createdAt());
    }

    @Override
    @Transactional
    public void rollback(final UpdateResponse response) {
        final MarketOutboxMessage saga = getUpdateSaga(response);
        if (response.status() == UpdateStatus.CANCELLED) {
            if (!Objects.equals(saga.updateId(), response.updateId())) {
                throw new ReplacementDomainException("시장 보상 응답의 변경 ID가 원래 변경과 일치하지 않습니다.");
            }
            final MarketOutboxMessage cancellation = market.getSaga(response.sagaId(), MarketOutboxMessage.CANCELLATION);
            final CollectionOutboxMessage approval = collection.getSaga(response.sagaId());
            if (saga.sagaStatus() == SagaStatus.COMPENSATED
                    && cancellation.sagaStatus() == SagaStatus.COMPENSATED
                    && approval.sagaStatus() == SagaStatus.COMPENSATED) {
                return;
            }
            if (saga.sagaStatus() != SagaStatus.COMPENSATING
                    || cancellation.sagaStatus() != SagaStatus.COMPENSATING
                    || approval.sagaStatus() != SagaStatus.COMPENSATING) {
                throw new ReplacementDomainException("시장 보상 응답을 처리할 수 있는 사가 단계가 아닙니다.");
            }
            final ReplacementCancelledEvent event = domain.cancelReplacement(
                    sagaHelper.findReplacement(response.replacementId()), response.failures());
            repository.save(event.replacement());
            market.updateSaga(saga, SagaStatus.COMPENSATED, response.updateId());
            market.updateSaga(cancellation, SagaStatus.COMPENSATED, null);
            collection.updateSaga(approval, SagaStatus.COMPENSATED);
            return;
        }
        if (saga.sagaStatus() != SagaStatus.STARTED) {
            if (saga.sagaStatus() == SagaStatus.COMPENSATED
                    && Objects.equals(saga.updateId(), response.updateId())
                    && collection.findSaga(response.sagaId()).isEmpty()) {
                return;
            }
            throw new ReplacementDomainException("기존 시장 사가 결과와 변경 실패 응답이 일치하지 않습니다.");
        }
        final ReplacementCancelledEvent event = domain.cancelReplacement(
                sagaHelper.findReplacement(response.replacementId()), response.failures());
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.COMPENSATED, response.updateId());
    }

    private MarketOutboxMessage getUpdateSaga(final UpdateResponse response) {
        final MarketOutboxMessage saga = market.getSaga(response.sagaId(), MarketOutboxMessage.UPDATE);
        if (!saga.replacementId().equals(response.replacementId().value())) {
            throw new ReplacementDomainException("시장 응답의 교체 ID가 원래 요청과 일치하지 않습니다.");
        }
        return saga;
    }
}
