package demo.replacement.dataaccess.entity;

import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import demo.saga.SagaStatus;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

@Builder
public record CollectionOutboxEntity(UUID messageId, UUID flowId, UUID sagaId, UUID replacementId,
                               Instant createdAt, String type, String payload, SagaStatus sagaStatus, OutboxStatus outboxStatus)
        implements MemoryOutbox.Entry<CollectionOutboxEntity> {
    @Override
    public CollectionOutboxEntity withOutboxStatus(final OutboxStatus next) {
        return new CollectionOutboxEntity(messageId, flowId, sagaId, replacementId, createdAt, type, payload,
                sagaStatus, next);
    }
}
