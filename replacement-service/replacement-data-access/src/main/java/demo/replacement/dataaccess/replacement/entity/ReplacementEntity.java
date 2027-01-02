package demo.replacement.dataaccess.replacement.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import demo.common.dataaccess.converter.FailureMessagesConverter;
import demo.common.domain.valueobject.TradeType;
import demo.replacement.domain.valueobject.ReplacementStatus;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "replacements")
public class ReplacementEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "collection_id", nullable = false)
    private UUID collectionId;

    @Column(name = "revision", nullable = false)
    private long revision;

    @Column(name = "market_code", nullable = false)
    private String marketCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "trade_type", nullable = false)
    private TradeType tradeType;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "price", nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @Column(name = "collected_at", nullable = false, secondPrecision = 9)
    private Instant collectedAt;

    @Column(name = "valid_until", nullable = false, secondPrecision = 9)
    private Instant validUntil;

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReplacementStatus status;

    @Convert(converter = FailureMessagesConverter.class)
    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "failure_messages", nullable = false, length = org.hibernate.Length.LONG32)
    private List<String> failureMessages = new ArrayList<>();

    @Builder
    public ReplacementEntity(final UUID id,
            final UUID productId,
            final UUID collectionId,
            final long revision,
            final String marketCode,
            final TradeType tradeType,
            final UUID itemId,
            final BigDecimal price,
            final Instant collectedAt,
            final Instant validUntil,
            final Instant createdAt,
            final ReplacementStatus status,
            final List<String> failureMessages) {
        this.id = id;
        this.productId = productId;
        this.collectionId = collectionId;
        this.revision = revision;
        this.marketCode = marketCode;
        this.tradeType = tradeType;
        this.itemId = itemId;
        this.price = price;
        this.collectedAt = collectedAt;
        this.validUntil = validUntil;
        this.createdAt = createdAt;
        this.status = status;
        this.failureMessages = new ArrayList<>(failureMessages);
    }
}
