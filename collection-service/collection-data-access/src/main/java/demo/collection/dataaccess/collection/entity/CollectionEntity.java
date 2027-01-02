package demo.collection.dataaccess.collection.entity;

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
@Table(name = "collections")
public class CollectionEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "price", nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(name = "collected_at", nullable = false, secondPrecision = 9)
    private Instant collectedAt;

    @Column(name = "valid_until", nullable = false, secondPrecision = 9)
    private Instant validUntil;

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Column(name = "revision", nullable = false)
    private long revision;

    @Column(name = "item_id")
    private @Nullable UUID itemId;

    @Builder
    public CollectionEntity(final UUID id,
            final UUID productId,
            final BigDecimal price,
            final Instant collectedAt,
            final Instant validUntil,
            final Instant createdAt,
            final long revision,
            final @Nullable UUID itemId) {
        this.id = id;
        this.productId = productId;
        this.price = price;
        this.collectedAt = collectedAt;
        this.validUntil = validUntil;
        this.createdAt = createdAt;
        this.revision = revision;
        this.itemId = itemId;
    }
}
