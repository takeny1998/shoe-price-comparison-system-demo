package demo.replacement.application;

import demo.common.domain.valueobject.ContributionStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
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
import java.util.Optional;
import java.util.UUID;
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
        final Optional<MarketOutboxMessage> current = market.findSaga(response.sagaId(), MarketOutboxMessage.UPDATE, SagaStatus.STARTED);
        if (current.isEmpty()) {
            return;
        }
        final MarketOutboxMessage saga = current.get();
        if (!saga.replacementId().equals(response.replacementId().value())) {
            return;
        }
        final UUID updateId = response.updateId();
        if (updateId == null) {
            throw new ReplacementDomainException("변경 완료 응답에는 변경 ID가 필요합니다.");
        }
        final ReplacementUpdatedEvent event = domain.updateReplacement(sagaHelper.findReplacement(response.replacementId()));
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.PROCESSING, updateId);
        collection.saveApprovalOutboxMessage(mapper.toApproval(event), saga.flowId(), saga.sagaId(), event.createdAt());
    }

    @Override
    @Transactional
    public void rollback(final UpdateResponse response) {
        final boolean compensation = response.status() == ContributionStatus.CANCELLED;
        final SagaStatus expected = compensation ? SagaStatus.COMPENSATING : SagaStatus.STARTED;
        final Optional<MarketOutboxMessage> current = market.findSaga(response.sagaId(), MarketOutboxMessage.UPDATE, expected);
        if (current.isEmpty()) {
            return;
        }
        final MarketOutboxMessage saga = current.get();
        if (!saga.replacementId().equals(response.replacementId().value())) {
            return;
        }
        if (compensation) {
            final UUID updateId = saga.updateId();
            if (updateId == null) {
                return;
            }
            if (!updateId.equals(response.updateId())) {
                return;
            }
        }
        final ReplacementCancelledEvent event = domain.cancelReplacement(sagaHelper.findReplacement(response.replacementId()), response.failures());
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.COMPENSATED, response.updateId());
        if (compensation) {
            market.findSaga(response.sagaId(), MarketOutboxMessage.CANCELLATION, SagaStatus.COMPENSATING)
                    .ifPresent(message -> market.updateSaga(message, SagaStatus.COMPENSATED, null));
            collection.findSaga(response.sagaId(), SagaStatus.COMPENSATING)
                    .ifPresent(message -> collection.updateSaga(message, SagaStatus.COMPENSATED));
        }
    }
}
