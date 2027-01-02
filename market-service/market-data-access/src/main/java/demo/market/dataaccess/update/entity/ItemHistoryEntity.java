package demo.market.dataaccess.update.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.jspecify.annotations.Nullable;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "item_history")
public class ItemHistoryEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "previous_update_id", nullable = false)
    private UUID previousUpdateId;

    @Column(name = "price", nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(name = "revision", nullable = false)
    private long revision;

    @Column(name = "collected_at", nullable = false, secondPrecision = 9)
    private Instant collectedAt;

    @Column(name = "valid_until", nullable = false, secondPrecision = 9)
    private Instant validUntil;

    @Column(name = "active", nullable = false)
    private boolean active;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "update_id", nullable = false)
    private @Nullable UpdateEntity update;

    @Builder
    public ItemHistoryEntity(final UUID id,
            final UUID itemId,
            final UUID previousUpdateId,
            final BigDecimal price,
            final long revision,
            final Instant collectedAt,
            final Instant validUntil,
            final boolean active) {
        this.id = id;
        this.itemId = itemId;
        this.previousUpdateId = previousUpdateId;
        this.price = price;
        this.revision = revision;
        this.collectedAt = collectedAt;
        this.validUntil = validUntil;
        this.active = active;
    }

    void setUpdate(final UpdateEntity update) {
        this.update = update;
    }
}
