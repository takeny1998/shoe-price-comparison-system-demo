package demo.replacement.application;

import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.ApprovalResponse;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.event.ReplacementApprovedEvent;
import demo.replacement.domain.event.ReplacementCancellationStartedEvent;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.saga.SagaStatus;
import demo.saga.SagaStep;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class ReplacementApprovalSaga implements SagaStep<ApprovalResponse> {
    private final ReplacementRepository repository;

    private final MarketOutboxHelper market;

    private final CollectionOutboxHelper collection;

    private final ReplacementDomainService domain;

    private final ReplacementDataMapper mapper;

    @Override
    @Transactional
    public void process(final ApprovalResponse response) {
        final CollectionOutboxMessage approval = getApprovalSaga(response);
        final MarketOutboxMessage saga =
                market.getMarketOutboxMessageBySagaIdAndType(
                        response.sagaId(), MarketOutboxMessage.UPDATE);
        if (approval.sagaStatus() == SagaStatus.SUCCEEDED && saga.sagaStatus() == SagaStatus.SUCCEEDED) {
            return;
        }

        if (approval.sagaStatus() != SagaStatus.PROCESSING || saga.sagaStatus() != SagaStatus.PROCESSING) {
            throw new ReplacementDomainException("기존 사가 결과와 승인 완료 응답이 일치하지 않습니다.");
        }

        final ReplacementApprovedEvent event = domain.approveReplacement(repository.getById(response.replacementId()));
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.SUCCEEDED, saga.updateId());
        collection.updateSaga(approval, SagaStatus.SUCCEEDED);
        market.saveConfirmOutboxMessage(mapper.toConfirm(event), saga.flowId(), saga.sagaId(), event.createdAt());
    }

    @Override
    @Transactional
    public void rollback(final ApprovalResponse response) {
        final CollectionOutboxMessage approval = getApprovalSaga(response);
        final MarketOutboxMessage saga =
                market.getMarketOutboxMessageBySagaIdAndType(
                        response.sagaId(), MarketOutboxMessage.UPDATE);
        if ((approval.sagaStatus() == SagaStatus.COMPENSATING && saga.sagaStatus() == SagaStatus.COMPENSATING)
                || (approval.sagaStatus() == SagaStatus.COMPENSATED && saga.sagaStatus() == SagaStatus.COMPENSATED)) {
            return;
        }

        if (approval.sagaStatus() != SagaStatus.PROCESSING || saga.sagaStatus() != SagaStatus.PROCESSING) {
            throw new ReplacementDomainException("기존 사가 결과와 승인 실패 응답이 일치하지 않습니다.");
        }

        final ReplacementCancellationStartedEvent event = domain.startReplacementCancellation(
                repository.getById(response.replacementId()), response.failures());
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.COMPENSATING, saga.updateId());
        collection.updateSaga(approval, SagaStatus.COMPENSATING);
        market.saveCancellationOutboxMessage(
                mapper.toCancellation(event), saga.flowId(), saga.sagaId(), event.createdAt());
    }

    private CollectionOutboxMessage getApprovalSaga(final ApprovalResponse response) {
        final CollectionOutboxMessage approval = collection.getApprovalOutboxMessageBySagaId(response.sagaId());
        if (!approval.replacementId().equals(response.replacementId().value())) {
            throw new ReplacementDomainException("승인 응답의 교체 ID가 원래 요청과 일치하지 않습니다.");
        }

        return approval;
    }
}
