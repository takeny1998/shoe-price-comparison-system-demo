package demo.market.dataaccess.item.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.TradeType;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "market_item", uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "item_id"}))
public class ItemEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "market_code", nullable = false)
    private String marketCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "trade_type", nullable = false)
    private TradeType tradeType;

    @Column(name = "update_id", nullable = false)
    private UUID updateId;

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

    @Builder
    public ItemEntity(final UUID id,
            final UUID productId,
            final UUID itemId,
            final String marketCode,
            final TradeType tradeType,
            final UUID updateId,
            final BigDecimal price,
            final long revision,
            final Instant collectedAt,
            final Instant validUntil,
            final boolean active) {
        this.id = id;
        this.productId = productId;
        this.itemId = itemId;
        this.marketCode = marketCode;
        this.tradeType = tradeType;
        this.updateId = updateId;
        this.price = price;
        this.revision = revision;
        this.collectedAt = collectedAt;
        this.validUntil = validUntil;
        this.active = active;
    }
}
