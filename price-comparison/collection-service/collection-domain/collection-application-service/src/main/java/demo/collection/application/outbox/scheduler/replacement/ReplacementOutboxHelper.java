package demo.collection.application.outbox.scheduler.replacement;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.outbox.model.replacement.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ProductReplacementEventPayload;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementOutboxHelper {
    private final ReplacementOutboxRepository repository;

    @Transactional
    public void updateOutboxMessage(final ReplacementOutboxMessage message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }

    @Transactional
    public void saveRequestOutboxMessage(final ProductReplacementEventPayload payload, final UUID flowId, final Instant createdAt) {
        repository.save(new ReplacementOutboxMessage(UUID.randomUUID(), flowId, null, createdAt,
                ReplacementOutboxMessage.REQUEST, OutboxJson.write(payload), OutboxStatus.STARTED));
    }

    @Transactional
    public void saveResponseOutboxMessage(final ApprovalResponse payload, final UUID flowId, final UUID sagaId, final Instant createdAt) {
        repository.save(new ReplacementOutboxMessage(UUID.randomUUID(), flowId, sagaId, createdAt,
                payload.cancellation() ? ReplacementOutboxMessage.CANCELLATION_RESPONSE : ReplacementOutboxMessage.APPROVAL_RESPONSE,
                OutboxJson.write(payload), OutboxStatus.STARTED));
    }

    @Transactional(readOnly = true)
    public List<ReplacementOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        return repository.findByTypeAndStatus(type, status);
    }

    @Transactional
    public boolean replayApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final var response = repository.findApprovalResponse(sagaId, cancellation);
        response.ifPresent(repository::queue);
        return response.isPresent();
    }
}
