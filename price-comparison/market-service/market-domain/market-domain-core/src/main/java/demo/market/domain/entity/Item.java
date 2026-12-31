package demo.market.domain.entity;

import demo.common.domain.entity.BaseEntity;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.valueobject.ItemHistoryId;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.UpdateId;

import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.UUID;

@Getter
@Accessors(fluent = true)
public final class Item extends BaseEntity<MarketItemId> {
    private final ProductId productId;

    private final ItemId itemId;

    private final String marketCode;

    private final TradeType tradeType;

    private UpdateId updateId;

    private Money price;

    private long revision;

    private PriceValidityPeriod period;

    private boolean active;

    @Builder
    public Item(final MarketItemId id, final ProductId productId, final ItemId itemId, final String marketCode,
                final TradeType tradeType, final UpdateId updateId, final Money price, final long revision,
                final PriceValidityPeriod period, final boolean active) {
        super(id);
        this.productId = productId;
        this.itemId = itemId;
        this.marketCode = marketCode;
        this.tradeType = tradeType;
        this.updateId = updateId;
        this.price = price;
        this.revision = revision;
        this.period = period;
        this.active = active;
    }

    public void replacePrice(final UpdateId nextId, final Money nextPrice, final long nextRevision,
                       final PriceValidityPeriod nextPeriod) {
        updateId = nextId;
        price = nextPrice;
        revision = nextRevision;
        period = nextPeriod;
        active = true;
    }

    public void supersede(final UpdateId nextId, final long nextRevision,
                               final PriceValidityPeriod nextPeriod) {
        updateId = nextId;
        revision = nextRevision;
        period = nextPeriod;
        active = false;
    }

    public void deactivate() {
        active = false;
    }

    public void restore(final ItemHistory history) {
        updateId = history.previousUpdateId();
        price = history.price();
        revision = history.revision();
        period = history.period();
        active = history.active();
    }

    public ItemHistory constructHistory() {
        return ItemHistory.builder()
                .id(new ItemHistoryId(UUID.randomUUID()))
                .itemId(itemId)
                .previousUpdateId(updateId)
                .price(price)
                .revision(revision)
                .period(period)
                .active(active)
                .build();
    }
}
