package demo.market.domain.entity;

import demo.common.domain.entity.BaseEntity;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.market.domain.valueobject.ItemHistoryId;
import demo.market.domain.valueobject.UpdateId;

import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class ItemHistory extends BaseEntity<ItemHistoryId> {
    private final ItemId itemId;

    private final UpdateId previousUpdateId;

    private final Money price;

    private final long revision;

    private final PriceValidityPeriod period;

    private final boolean active;

    @Builder
    public ItemHistory(final ItemHistoryId id, final ItemId itemId, final UpdateId previousUpdateId, final Money price,
                       final long revision, final PriceValidityPeriod period, final boolean active) {
        super(id);
        this.itemId = itemId;
        this.previousUpdateId = previousUpdateId;
        this.price = price;
        this.revision = revision;
        this.period = period;
        this.active = active;
    }
}
