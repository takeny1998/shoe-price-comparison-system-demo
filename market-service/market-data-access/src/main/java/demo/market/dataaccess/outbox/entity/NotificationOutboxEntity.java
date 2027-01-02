package demo.market.dataaccess.outbox.entity;

import demo.outbox.OutboxStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "notification_outbox")
public class NotificationOutboxEntity {
    @Id
    @Column(name = "message_id", nullable = false)
    private UUID messageId;

    @Column(name = "flow_id", nullable = false)
    private UUID flowId;

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Lob
    @Column(name = "payload", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "outbox_status", nullable = false)
    private OutboxStatus outboxStatus;

    public NotificationOutboxEntity(final UUID messageId,
            final UUID flowId,
            final Instant createdAt,
            final String payload,
            final OutboxStatus outboxStatus) {
        this.messageId = messageId;
        this.flowId = flowId;
        this.createdAt = createdAt;
        this.payload = payload;
        this.outboxStatus = outboxStatus;
    }

    public NotificationOutboxEntity withOutboxStatus(final OutboxStatus next) {
        return new NotificationOutboxEntity(messageId, flowId, createdAt, payload, next);
    }
}
