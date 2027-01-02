package demo.replacement.application.outbox.scheduler.market;

import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.model.market.UpdateCancellationEventPayload;
import demo.replacement.application.outbox.model.market.UpdateConfirmEventPayload;
import demo.replacement.application.outbox.model.market.UpdateEventPayload;
import demo.replacement.application.ports.output.repository.MarketOutboxRepository;
import demo.replacement.domain.exception.ReplacementNotFoundException;
import demo.saga.SagaStatus;

import lombok.RequiredArgsConstructor;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class MarketOutboxHelper {
    private final MarketOutboxRepository repository;

    @Transactional
    public void saveUpdateOutboxMessage(
            final UpdateEventPayload payload,
            final UUID flowId,
            final UUID sagaId,
            final Instant createdAt) {
        repository.save(
                MarketOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flowId)
                        .sagaId(sagaId)
                        .replacementId(payload.replacementId())
                        .createdAt(createdAt)
                        .type(MarketOutboxMessage.UPDATE)
                        .payload(OutboxJson.write(payload))
                        .updateId(null)
                        .sagaStatus(SagaStatus.STARTED)
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional
    public void saveCancellationOutboxMessage(
            final UpdateCancellationEventPayload payload,
            final UUID flowId,
            final UUID sagaId,
            final Instant createdAt) {
        repository.save(
                MarketOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flowId)
                        .sagaId(sagaId)
                        .replacementId(payload.replacementId())
                        .createdAt(createdAt)
                        .type(MarketOutboxMessage.CANCELLATION)
                        .payload(OutboxJson.write(payload))
                        .updateId(null)
                        .sagaStatus(SagaStatus.COMPENSATING)
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional
    public void saveConfirmOutboxMessage(
            final UpdateConfirmEventPayload payload,
            final UUID flowId,
            final UUID sagaId,
            final Instant createdAt) {
        repository.save(
                MarketOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flowId)
                        .sagaId(sagaId)
                        .replacementId(payload.replacementId())
                        .createdAt(createdAt)
                        .type(MarketOutboxMessage.CONFIRM)
                        .payload(OutboxJson.write(payload))
                        .updateId(null)
                        .sagaStatus(SagaStatus.SUCCEEDED)
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional(readOnly = true)
    public MarketOutboxMessage getMarketOutboxMessageBySagaIdAndType(final UUID sagaId, final String type) {
        return repository
                .findBySagaIdAndType(sagaId, type)
                .orElseThrow(
                        () ->
                                new ReplacementNotFoundException(
                                        "시장 사가 기록을 찾을 수 없습니다. ID=" + sagaId + ", 유형=" + type));
    }

    @Transactional
    public void updateSaga(final MarketOutboxMessage message, final SagaStatus next, final @Nullable UUID updateId) {
        repository.save(message.withSaga(next, updateId));
    }

    @Transactional(readOnly = true)
    public List<MarketOutboxMessage> findReadyUpdates() {
        return repository
                .findByTypeAndStatus(MarketOutboxMessage.UPDATE, OutboxStatus.STARTED)
                .stream()
                .filter(message -> message.sagaStatus() == SagaStatus.STARTED)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MarketOutboxMessage> findReadyCancellations() {
        return repository
                .findByTypeAndStatus(MarketOutboxMessage.CANCELLATION, OutboxStatus.STARTED)
                .stream()
                .filter(message -> message.sagaStatus() == SagaStatus.COMPENSATING)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MarketOutboxMessage> findReadyConfirms() {
        return repository.findByTypeAndStatus(MarketOutboxMessage.CONFIRM, OutboxStatus.STARTED);
    }

    @Transactional
    public void updateOutboxStatus(final MarketOutboxMessage message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }
}
