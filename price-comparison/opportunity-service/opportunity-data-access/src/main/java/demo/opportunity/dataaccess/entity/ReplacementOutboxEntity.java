package demo.opportunity.dataaccess.entity;

import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import java.time.Instant;
import java.util.UUID;

public record ReplacementOutboxEntity(UUID messageId, UUID flowId, UUID sagaId, Instant createdAt,
                                      String type, String payload, OutboxStatus outboxStatus)
        implements MemoryOutbox.Entry<ReplacementOutboxEntity> {
    @Override
    public ReplacementOutboxEntity withOutboxStatus(final OutboxStatus status) {
        return new ReplacementOutboxEntity(messageId, flowId, sagaId, createdAt, type, payload, status);
    }
}
