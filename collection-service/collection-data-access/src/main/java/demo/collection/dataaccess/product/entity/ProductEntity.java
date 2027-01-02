package demo.collection.dataaccess.product.entity;

import demo.common.domain.valueobject.TradeType;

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
@Table(
        name = "products",
        uniqueConstraints =
                @UniqueConstraint(
                        columnNames = {"market_code", "market_product_code", "trade_type"}))
public class ProductEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "market_code", nullable = false)
    private String marketCode;

    @Column(name = "market_product_code", nullable = false)
    private String marketProductCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "trade_type", nullable = false)
    private TradeType tradeType;

    @Column(name = "collection_id")
    private @Nullable UUID collectionId;

    @Column(name = "collected_at", secondPrecision = 9)
    private @Nullable Instant collectedAt;

    @Builder
    public ProductEntity(final UUID id,
            final String marketCode,
            final String marketProductCode,
            final TradeType tradeType,
            final @Nullable UUID collectionId,
            final @Nullable Instant collectedAt) {
        this.id = id;
        this.marketCode = marketCode;
        this.marketProductCode = marketProductCode;
        this.tradeType = tradeType;
        this.collectionId = collectionId;
        this.collectedAt = collectedAt;
    }
}
