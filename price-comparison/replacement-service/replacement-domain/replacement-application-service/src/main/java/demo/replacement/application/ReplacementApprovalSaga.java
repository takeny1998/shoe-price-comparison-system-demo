package demo.replacement.application;

import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.ApprovalResponse;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainService;
import demo.replacement.domain.event.ReplacementApprovedEvent;
import demo.replacement.domain.event.ReplacementCancellationStartedEvent;
import demo.saga.SagaStatus;
import demo.saga.SagaStep;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementApprovalSaga implements SagaStep<ApprovalResponse> {
    private final ReplacementRepository repository;
    private final MarketOutboxHelper market;
    private final CollectionOutboxHelper collection;
    private final ReplacementDomainService domain;
    private final ReplacementDataMapper mapper;
    private final ReplacementSagaHelper sagaHelper;

    @Override
    @Transactional
    public void process(final ApprovalResponse response) {
        final Optional<CollectionOutboxMessage> current = collection.findSaga(response.sagaId(), SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final CollectionOutboxMessage approval = current.get();
        if (!approval.replacementId().equals(response.replacementId().value())) {
            return;
        }
        final Optional<MarketOutboxMessage> update = market.findSaga(response.sagaId(), MarketOutboxMessage.UPDATE, SagaStatus.PROCESSING);
        if (update.isEmpty()) {
            return;
        }
        final MarketOutboxMessage saga = update.get();
        if (!saga.replacementId().equals(response.replacementId().value())) {
            return;
        }
        final ReplacementApprovedEvent event = domain.approveReplacement(sagaHelper.findReplacement(response.replacementId()));
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.SUCCEEDED, saga.updateId());
        collection.updateSaga(approval, SagaStatus.SUCCEEDED);
        market.saveConfirmOutboxMessage(mapper.toConfirm(event), saga.flowId(), saga.sagaId(), event.createdAt());
    }

    @Override
    @Transactional
    public void rollback(final ApprovalResponse response) {
        final Optional<CollectionOutboxMessage> current = collection.findSaga(response.sagaId(), SagaStatus.PROCESSING);
        if (current.isEmpty()) {
            return;
        }
        final CollectionOutboxMessage approval = current.get();
        if (!approval.replacementId().equals(response.replacementId().value())) {
            return;
        }
        final Optional<MarketOutboxMessage> update = market.findSaga(response.sagaId(), MarketOutboxMessage.UPDATE, SagaStatus.PROCESSING);
        if (update.isEmpty()) {
            return;
        }
        final MarketOutboxMessage saga = update.get();
        if (!saga.replacementId().equals(response.replacementId().value())) {
            return;
        }
        final ReplacementCancellationStartedEvent event = domain.startReplacementCancellation(
                sagaHelper.findReplacement(response.replacementId()), response.failures());
        repository.save(event.replacement());
        market.updateSaga(saga, SagaStatus.COMPENSATING, saga.updateId());
        collection.updateSaga(approval, SagaStatus.COMPENSATING);
        market.saveCancellationOutboxMessage(mapper.toCancellation(event), saga.flowId(), saga.sagaId(), event.createdAt());
    }
}
