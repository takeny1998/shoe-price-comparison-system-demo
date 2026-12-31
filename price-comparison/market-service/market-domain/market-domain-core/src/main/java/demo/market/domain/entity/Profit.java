package demo.market.domain.entity;

import demo.common.domain.entity.BaseEntity;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;

import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class Profit extends BaseEntity<ProfitId> {
    private final ItemId itemId;

    private final UpdateId buyingUpdateId;

    private final UpdateId sellingUpdateId;

    private final String buyingMarketCode;

    private final String sellingMarketCode;

    private final Money buyingPrice;

    private final Money sellingPrice;

    private final Money amount;

    @Builder
    public Profit(final ProfitId id, final ItemId itemId, final UpdateId buyingUpdateId, final UpdateId sellingUpdateId,
                  final String buyingMarketCode, final String sellingMarketCode, final Money buyingPrice,
                  final Money sellingPrice, final Money amount) {
        super(id);
        this.itemId = itemId;
        this.buyingUpdateId = buyingUpdateId;
        this.sellingUpdateId = sellingUpdateId;
        this.buyingMarketCode = buyingMarketCode;
        this.sellingMarketCode = sellingMarketCode;
        this.buyingPrice = buyingPrice;
        this.sellingPrice = sellingPrice;
        this.amount = amount;
    }
}
