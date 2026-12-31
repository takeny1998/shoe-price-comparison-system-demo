package demo.market.dataaccess.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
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
@Table(name = "profit")
public class ProfitEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "buying_update_id", nullable = false)
    private UUID buyingUpdateId;

    @Column(name = "selling_update_id", nullable = false)
    private UUID sellingUpdateId;

    @Column(name = "buying_market_code", nullable = false)
    private String buyingMarketCode;

    @Column(name = "selling_market_code", nullable = false)
    private String sellingMarketCode;

    @Column(name = "buying_price", nullable = false, precision = 19, scale = 2)
    private BigDecimal buyingPrice;

    @Column(name = "selling_price", nullable = false, precision = 19, scale = 2)
    private BigDecimal sellingPrice;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "published", nullable = false)
    private boolean published;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comparison_id", nullable = false)
    private @Nullable ComparisonEntity comparison;

    @Builder
    public ProfitEntity(final UUID id,
            final UUID itemId,
            final UUID buyingUpdateId,
            final UUID sellingUpdateId,
            final String buyingMarketCode,
            final String sellingMarketCode,
            final BigDecimal buyingPrice,
            final BigDecimal sellingPrice,
            final BigDecimal amount) {
        this.id = id;
        this.itemId = itemId;
        this.buyingUpdateId = buyingUpdateId;
        this.sellingUpdateId = sellingUpdateId;
        this.buyingMarketCode = buyingMarketCode;
        this.sellingMarketCode = sellingMarketCode;
        this.buyingPrice = buyingPrice;
        this.sellingPrice = sellingPrice;
        this.amount = amount;
    }

    void setComparison(final ComparisonEntity comparison) {
        this.comparison = comparison;
    }
}
