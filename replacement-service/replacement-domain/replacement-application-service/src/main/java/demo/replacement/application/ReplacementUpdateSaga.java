package demo.replacement.application;

import demo.common.domain.valueobject.UpdateStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.event.ReplacementCancelledEvent;
import demo.replacement.domain.event.ReplacementUpdatedEvent;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.saga.SagaStatus;
import demo.saga.SagaStep;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@RequiredArgsConstructor
@Service
public class ReplacementUpdateSaga implements SagaStep<UpdateResponse> {
    private final ReplacementRepository repository;

    private final MarketOutboxHelper market;

    private final CollectionOutboxHelper collection;

    private final ReplacementDomainService domain;

    private final ReplacementDataMapper mapper;

    @Override
    @Transactional
    public void process(final UpdateResponse response) {
        final MarketOutboxMessage saga = getUpdateSaga(response);
        if (saga.sagaStatus() != SagaStatus.STARTED) {
            if (!Objects.equals(saga.updateId(), response.updateId()) || wasRejectedByMarket(saga)) {
                throw new ReplacementDomainException("기존 시장 사가 결과와 변경 완료 응답이 일치하지 않습니다.");
            }

            return;
        }

        final ReplacementUpdatedEvent event = domain.recordPriceApplied(repository.getById(response.replacementId()));
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.PROCESSING, response.updateId());
        collection.saveApprovalOutboxMessage(mapper.toApproval(event), saga.flowId(), saga.sagaId(), event.createdAt());
    }

    @Override
    @Transactional
    public void rollback(final UpdateResponse response) {
        final MarketOutboxMessage updateRequest = getUpdateSaga(response);
        if (response.status() == UpdateStatus.CANCELLED) {
            completeCompensation(updateRequest, response);
            return;
        }

        if (updateRequest.sagaStatus() == SagaStatus.STARTED) {
            cancelReplacement(updateRequest, response);
            return;
        }

        if (!Objects.equals(updateRequest.updateId(), response.updateId()) || !wasRejectedByMarket(updateRequest)) {
            throw new ReplacementDomainException("기존 시장 사가 결과와 변경 실패 응답이 일치하지 않습니다.");
        }
    }

    private void completeCompensation(final MarketOutboxMessage updateRequest, final UpdateResponse response) {
        if (!Objects.equals(updateRequest.updateId(), response.updateId())) {
            throw new ReplacementDomainException("시장 보상 응답의 변경 ID가 원래 변경과 일치하지 않습니다.");
        }

        final MarketOutboxMessage cancellation =
                market.getMarketOutboxMessageBySagaIdAndType(
                        response.sagaId(), MarketOutboxMessage.CANCELLATION);
        final CollectionOutboxMessage approval = collection.getApprovalOutboxMessageBySagaId(response.sagaId());
        if (updateRequest.sagaStatus() == SagaStatus.COMPENSATED
                && cancellation.sagaStatus() == SagaStatus.COMPENSATED
                && approval.sagaStatus() == SagaStatus.COMPENSATED) {
            return;
        }

        if (updateRequest.sagaStatus() != SagaStatus.COMPENSATING
                || cancellation.sagaStatus() != SagaStatus.COMPENSATING
                || approval.sagaStatus() != SagaStatus.COMPENSATING) {
            throw new ReplacementDomainException("시장 보상 응답을 처리할 수 있는 사가 단계가 아닙니다.");
        }

        cancelReplacement(updateRequest, response);
        market.updateSaga(cancellation, SagaStatus.COMPENSATED, null);
        collection.updateSaga(approval, SagaStatus.COMPENSATED);
    }

    private void cancelReplacement(final MarketOutboxMessage updateRequest, final UpdateResponse response) {
        final ReplacementCancelledEvent event = domain.cancelReplacement(
                repository.getById(response.replacementId()), response.failures());
        repository.save(event.replacement());
        market.updateSaga(updateRequest, SagaStatus.COMPENSATED, response.updateId());
    }

    private boolean wasRejectedByMarket(final MarketOutboxMessage saga) {
        return saga.sagaStatus() == SagaStatus.COMPENSATED
                && collection.findApprovalOutboxMessageBySagaId(saga.sagaId()).isEmpty();
    }

    private MarketOutboxMessage getUpdateSaga(final UpdateResponse response) {
        final MarketOutboxMessage saga =
                market.getMarketOutboxMessageBySagaIdAndType(
                        response.sagaId(), MarketOutboxMessage.UPDATE);
        if (!saga.replacementId().equals(response.replacementId().value())) {
            throw new ReplacementDomainException("시장 응답의 교체 ID가 원래 요청과 일치하지 않습니다.");
        }

        return saga;
    }
}
