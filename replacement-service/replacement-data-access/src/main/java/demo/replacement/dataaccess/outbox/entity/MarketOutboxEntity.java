package demo.replacement.dataaccess.outbox.entity;

import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;

import jakarta.persistence.*;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import org.jspecify.annotations.Nullable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "market_outbox")
public class MarketOutboxEntity {
    @Id
    @Column(name = "message_id", nullable = false)
    private UUID messageId;

    @Column(name = "flow_id", nullable = false)
    private UUID flowId;

    @Column(name = "saga_id", nullable = false)
    private UUID sagaId;

    @Column(name = "replacement_id", nullable = false)
    private UUID replacementId;

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Column(name = "type", nullable = false)
    private String type;

    @Lob
    @Column(name = "payload", nullable = false)
    private String payload;

    @Column(name = "update_id")
    private @Nullable UUID updateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "saga_status", nullable = false)
    private SagaStatus sagaStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "outbox_status", nullable = false)
    private OutboxStatus outboxStatus;

    @Builder
    public MarketOutboxEntity(final UUID messageId,
            final UUID flowId,
            final UUID sagaId,
            final UUID replacementId,
            final Instant createdAt,
            final String type,
            final String payload,
            final @Nullable UUID updateId,
            final SagaStatus sagaStatus,
            final OutboxStatus outboxStatus) {
        this.messageId = messageId;
        this.flowId = flowId;
        this.sagaId = sagaId;
        this.replacementId = replacementId;
        this.createdAt = createdAt;
        this.type = type;
        this.payload = payload;
        this.updateId = updateId;
        this.sagaStatus = sagaStatus;
        this.outboxStatus = outboxStatus;
    }

    public MarketOutboxEntity withOutboxStatus(final OutboxStatus next) {
        return new MarketOutboxEntity(
                messageId,
                flowId,
                sagaId,
                replacementId,
                createdAt,
                type,
                payload,
                updateId,
                sagaStatus,
                next);
    }
}
