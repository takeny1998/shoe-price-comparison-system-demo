package demo.replacement.application.outbox.scheduler.market;

import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.model.market.UpdateEventPayload;
import demo.replacement.application.outbox.model.market.UpdateCancellationEventPayload;
import demo.replacement.application.outbox.model.market.UpdateConfirmEventPayload;
import demo.replacement.application.ports.output.repository.MarketOutboxRepository;
import demo.replacement.domain.exception.ReplacementNotFoundException;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class MarketOutboxHelper {
    private final MarketOutboxRepository repository;

    @Transactional
    public void saveUpdateOutboxMessage(final UpdateEventPayload payload, final UUID flowId, final UUID sagaId, final Instant createdAt) {
        repository.save(new MarketOutboxMessage(UUID.randomUUID(), flowId, sagaId, payload.replacementId(), createdAt,
                MarketOutboxMessage.UPDATE, OutboxJson.write(payload), null, SagaStatus.STARTED, OutboxStatus.STARTED));
    }

    @Transactional
    public void saveCancellationOutboxMessage(final UpdateCancellationEventPayload payload, final UUID flowId, final UUID sagaId,
                                              final Instant createdAt) {
        repository.save(new MarketOutboxMessage(UUID.randomUUID(), flowId, sagaId, payload.replacementId(), createdAt,
                MarketOutboxMessage.CANCELLATION, OutboxJson.write(payload), null, SagaStatus.COMPENSATING, OutboxStatus.STARTED));
    }

    @Transactional
    public void saveConfirmOutboxMessage(final UpdateConfirmEventPayload payload, final UUID flowId, final UUID sagaId, final Instant createdAt) {
        repository.save(new MarketOutboxMessage(UUID.randomUUID(), flowId, sagaId, payload.replacementId(), createdAt,
                MarketOutboxMessage.CONFIRM, OutboxJson.write(payload), null, SagaStatus.SUCCEEDED, OutboxStatus.STARTED));
    }

    @Transactional(readOnly = true)
    public MarketOutboxMessage getSaga(final UUID sagaId, final String type) {
        return repository.findBySagaIdAndType(sagaId, type).orElseThrow(
                () -> new ReplacementNotFoundException("시장 사가 기록을 찾을 수 없습니다. ID=" + sagaId + ", 유형=" + type));
    }

    @Transactional
    public void updateSaga(final MarketOutboxMessage message, final SagaStatus next, final @Nullable UUID updateId) {
        repository.save(message.withSaga(next, updateId));
    }

    @Transactional(readOnly = true)
    public List<MarketOutboxMessage> findReadyUpdates() {
        return repository.findByTypeAndStatus(MarketOutboxMessage.UPDATE, OutboxStatus.STARTED).stream()
                .filter(message -> message.sagaStatus() == SagaStatus.STARTED).toList();
    }

    @Transactional(readOnly = true)
    public List<MarketOutboxMessage> findReadyCancellations() {
        return repository.findByTypeAndStatus(MarketOutboxMessage.CANCELLATION, OutboxStatus.STARTED).stream()
                .filter(message -> message.sagaStatus() == SagaStatus.COMPENSATING).toList();
    }

    @Transactional(readOnly = true)
    public List<MarketOutboxMessage> findReadyConfirms() {
        return repository.findByTypeAndStatus(MarketOutboxMessage.CONFIRM, OutboxStatus.STARTED);
    }

    @Transactional
    public void updateOutboxMessage(final MarketOutboxMessage message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }
}
