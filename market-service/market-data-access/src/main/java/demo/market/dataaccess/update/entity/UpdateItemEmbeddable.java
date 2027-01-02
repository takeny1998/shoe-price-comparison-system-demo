package demo.market.dataaccess.update.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.TradeType;

@Embeddable
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UpdateItemEmbeddable {
    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "trade_type", nullable = false)
    private TradeType tradeType;

    @Column(name = "price", nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    public UpdateItemEmbeddable(final UUID itemId,
            final TradeType tradeType,
            final BigDecimal price) {
        this.itemId = itemId;
        this.tradeType = tradeType;
        this.price = price;
    }
}
