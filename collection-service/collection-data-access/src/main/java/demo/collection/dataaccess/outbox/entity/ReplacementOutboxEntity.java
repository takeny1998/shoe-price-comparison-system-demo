package demo.collection.dataaccess.outbox.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.jspecify.annotations.Nullable;

import demo.outbox.OutboxStatus;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "replacement_outbox")
public class ReplacementOutboxEntity {
    @Id
    @Column(name = "message_id", nullable = false)
    private UUID messageId;

    @Column(name = "flow_id", nullable = false)
    private UUID flowId;

    @Column(name = "saga_id")
    private @Nullable UUID sagaId;

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Column(name = "type", nullable = false)
    private String type;

    @Lob
    @Column(name = "payload", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "outbox_status", nullable = false)
    private OutboxStatus outboxStatus;

    public ReplacementOutboxEntity(final UUID messageId,
            final UUID flowId,
            final @Nullable UUID sagaId,
            final Instant createdAt,
            final String type,
            final String payload,
            final OutboxStatus outboxStatus) {
        this.messageId = messageId;
        this.flowId = flowId;
        this.sagaId = sagaId;
        this.createdAt = createdAt;
        this.type = type;
        this.payload = payload;
        this.outboxStatus = outboxStatus;
    }

    public ReplacementOutboxEntity withOutboxStatus(final OutboxStatus next) {
        return new ReplacementOutboxEntity(messageId, flowId, sagaId, createdAt, type, payload, next);
    }
}
