package demo.replacement.application.outbox.scheduler.collection;

import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.collection.ReplacementApprovalEventPayload;
import demo.replacement.application.ports.output.repository.CollectionOutboxRepository;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class CollectionOutboxHelper {
    private final CollectionOutboxRepository repository;

    @Transactional
    public void saveApprovalOutboxMessage(final ReplacementApprovalEventPayload payload, final UUID flowId,
                                          final UUID sagaId, final Instant createdAt) {
        repository.save(new CollectionOutboxMessage(UUID.randomUUID(), flowId, sagaId, payload.replacementId(),
                createdAt, CollectionOutboxMessage.APPROVAL, OutboxJson.write(payload), SagaStatus.PROCESSING, OutboxStatus.STARTED));
    }

    @Transactional(readOnly = true)
    public Optional<CollectionOutboxMessage> findSaga(final UUID sagaId, final SagaStatus status) {
        return repository.findBySagaIdAndTypeAndSagaStatus(sagaId, CollectionOutboxMessage.APPROVAL, status);
    }

    @Transactional
    public void updateSaga(final CollectionOutboxMessage message, final SagaStatus next) {
        repository.save(message.withSaga(next));
    }

    @Transactional(readOnly = true)
    public List<CollectionOutboxMessage> findReadyApprovals() {
        return repository.findByTypeAndStatus(CollectionOutboxMessage.APPROVAL, OutboxStatus.STARTED).stream()
                .filter(message -> message.sagaStatus() == SagaStatus.PROCESSING).toList();
    }

    @Transactional
    public void updateOutboxMessage(final CollectionOutboxMessage message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }
}
