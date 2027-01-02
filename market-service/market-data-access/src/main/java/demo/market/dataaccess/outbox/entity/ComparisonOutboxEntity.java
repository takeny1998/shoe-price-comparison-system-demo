package demo.market.dataaccess.outbox.entity;

import demo.outbox.OutboxStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "comparison_outbox")
public class ComparisonOutboxEntity {
    @Id
    @Column(name = "update_id", nullable = false)
    private UUID updateId;

    @Enumerated(EnumType.STRING)
    @Column(name = "outbox_status", nullable = false)
    private OutboxStatus outboxStatus;

    public ComparisonOutboxEntity(final UUID updateId, final OutboxStatus outboxStatus) {
        this.updateId = updateId;
        this.outboxStatus = outboxStatus;
    }
}
