package demo.replacement.application.outbox.scheduler.collection;

import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.collection.ReplacementApprovalEventPayload;
import demo.replacement.application.ports.output.repository.CollectionOutboxRepository;
import demo.replacement.domain.exception.ReplacementNotFoundException;
import demo.saga.SagaStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class CollectionOutboxHelper {
    private final CollectionOutboxRepository repository;

    @Transactional
    public void saveApprovalOutboxMessage(final ReplacementApprovalEventPayload payload, final UUID flowId,
                                          final UUID sagaId, final Instant createdAt) {
        repository.save(
                CollectionOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flowId)
                        .sagaId(sagaId)
                        .replacementId(payload.replacementId())
                        .createdAt(createdAt)
                        .type(CollectionOutboxMessage.APPROVAL)
                        .payload(OutboxJson.write(payload))
                        .sagaStatus(SagaStatus.PROCESSING)
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional(readOnly = true)
    public Optional<CollectionOutboxMessage> findApprovalOutboxMessageBySagaId(final UUID sagaId) {
        return repository.findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL);
    }

    @Transactional(readOnly = true)
    public CollectionOutboxMessage getApprovalOutboxMessageBySagaId(final UUID sagaId) {
        return repository
                .findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL)
                .orElseThrow(
                () -> new ReplacementNotFoundException("승인 사가 기록을 찾을 수 없습니다. ID=" + sagaId));
    }

    @Transactional
    public void updateSaga(final CollectionOutboxMessage message, final SagaStatus next) {
        repository.save(message.withSaga(next));
    }

    @Transactional(readOnly = true)
    public List<CollectionOutboxMessage> findReadyApprovals() {
        return repository
                .findByTypeAndStatus(CollectionOutboxMessage.APPROVAL, OutboxStatus.STARTED)
                .stream()
                .filter(message -> message.sagaStatus() == SagaStatus.PROCESSING)
                .toList();
    }

    @Transactional
    public void updateOutboxStatus(final CollectionOutboxMessage message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }
}
