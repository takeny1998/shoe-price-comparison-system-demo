package demo.opportunity.domain.entity;

import demo.common.domain.entity.BaseEntity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.ProductId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;

import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.Builder;

@Getter
@Accessors(fluent = true)
public final class Profit extends BaseEntity<ProfitId> {
    private final ItemId entryId;
    private final String sellingMarketCode;
    private final String buyingMarketCode;
    private final ProductId sellingProductId;
    private final ProductId buyingProductId;
    private final ReplacementId sellingReplacementId;
    private final ReplacementId buyingReplacementId;
    private final Money sellingPrice;
    private final Money buyingPrice;
    private final Money amount;
    private final Instant createdAt;

    @Builder
    public Profit(final ProfitId id, final ItemId entryId, final String sellingMarketCode,
                  final String buyingMarketCode, final ProductId sellingProductId,
                  final ProductId buyingProductId, final ReplacementId sellingReplacementId,
                  final ReplacementId buyingReplacementId, final Money sellingPrice, final Money buyingPrice,
                  final Money amount, final Instant createdAt) {
        super(id);
        this.entryId = entryId;
        this.sellingMarketCode = sellingMarketCode;
        this.buyingMarketCode = buyingMarketCode;
        this.sellingProductId = sellingProductId;
        this.buyingProductId = buyingProductId;
        this.sellingReplacementId = sellingReplacementId;
        this.buyingReplacementId = buyingReplacementId;
        this.sellingPrice = sellingPrice;
        this.buyingPrice = buyingPrice;
        this.amount = amount;
        this.createdAt = createdAt;
    }

}
