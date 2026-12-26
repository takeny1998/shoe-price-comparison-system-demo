package demo.replacement.dataaccess.entity;

import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import demo.saga.SagaStatus;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import lombok.Builder;

@Builder
public record MarketOutboxEntity(UUID messageId, UUID flowId, UUID sagaId, UUID replacementId,
                               Instant createdAt, String type, String payload, @Nullable UUID updateId,
                               SagaStatus sagaStatus, OutboxStatus outboxStatus)
        implements MemoryOutbox.Entry<MarketOutboxEntity> {
    @Override
    public MarketOutboxEntity withOutboxStatus(final OutboxStatus next) {
        return new MarketOutboxEntity(messageId, flowId, sagaId, replacementId, createdAt, type, payload,
                updateId, sagaStatus, next);
    }
}
