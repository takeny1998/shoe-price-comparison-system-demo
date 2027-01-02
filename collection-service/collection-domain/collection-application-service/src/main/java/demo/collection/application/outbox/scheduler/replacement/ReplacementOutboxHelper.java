package demo.collection.application.outbox.scheduler.replacement;

import demo.collection.application.outbox.model.replacement.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ProductReplacementEventPayload;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public class ReplacementOutboxHelper {
    private final ReplacementOutboxRepository repository;

    @Transactional
    public void updateOutboxStatus(final ReplacementOutboxMessage message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }

    @Transactional
    public void saveRequestOutboxMessage(
            final ProductReplacementEventPayload payload,
            final UUID flowId,
            final Instant createdAt) {
        repository.save(
                ReplacementOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flowId)
                        .sagaId(null)
                        .createdAt(createdAt)
                        .type(ReplacementOutboxMessage.REQUEST)
                        .payload(OutboxJson.write(payload))
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional
    public void saveResponseOutboxMessage(
            final ApprovalResponse payload,
            final UUID flowId,
            final UUID sagaId,
            final Instant createdAt) {
        repository.save(
                ReplacementOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flowId)
                        .sagaId(sagaId)
                        .createdAt(createdAt)
                        .type(
                                payload.cancellation()
                                        ? ReplacementOutboxMessage.CANCELLATION_RESPONSE
                                        : ReplacementOutboxMessage.APPROVAL_RESPONSE)
                        .payload(OutboxJson.write(payload))
                        .outboxStatus(OutboxStatus.STARTED)
                        .build());
    }

    @Transactional(readOnly = true)
    public List<ReplacementOutboxMessage> findByTypeAndStatus(final String type, final OutboxStatus status) {
        return repository.findByTypeAndStatus(type, status);
    }

    @Transactional
    public boolean replayApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<ReplacementOutboxMessage> response = repository.findApprovalResponse(sagaId, cancellation);
        response.ifPresent(repository::queue);
        return response.isPresent();
    }
}
