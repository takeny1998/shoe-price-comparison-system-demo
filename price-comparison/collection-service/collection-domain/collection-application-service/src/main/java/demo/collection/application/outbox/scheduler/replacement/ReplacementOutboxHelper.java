package demo.collection.application.outbox.scheduler.replacement;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ProductReplacementEventPayload;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.Type;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.outbox.OutboxStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ReplacementOutboxHelper {
    private final ReplacementOutboxRepository repository;

    @Transactional
    public void updateOutboxMessage(final ReplacementOutboxMessage<?> message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }

    @Transactional
    public void saveRequestOutboxMessage(final ProductReplacementEventPayload payload, final UUID flowId, final Instant createdAt) {
        repository.saveReplacementRequest(new ReplacementOutboxMessage<>(UUID.randomUUID(), flowId, Optional.empty(),
                createdAt, Type.COLLECTION_FLOW_NAME, payload));
    }

    @Transactional
    public void saveResponseOutboxMessage(final ApprovalResponse payload, final Instant createdAt) {
        repository.saveApprovalResponse(new ReplacementOutboxMessage<>(UUID.randomUUID(), payload.flowId(),
                Optional.of(payload.sagaId()), createdAt, Type.REPLACEMENT_SAGA_NAME, payload));
    }

    @Transactional(readOnly = true)
    public List<ReplacementOutboxMessage<?>> findByTypeAndStatus(final Type type, final OutboxStatus status) {
        return repository.findByTypeAndStatus(type, status);
    }

    @Transactional
    public boolean replayApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<ReplacementOutboxMessage<?>> response = repository.findApprovalResponse(sagaId, cancellation);
        response.ifPresent(repository::queue);
        return response.isPresent();
    }
}
