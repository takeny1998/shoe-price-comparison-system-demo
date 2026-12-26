package demo.market.domain.entity;

import demo.common.domain.entity.BaseEntity;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.valueobject.ItemHistoryId;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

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
    private Instant collectedAt;
    private Instant validUntil;
    private boolean active;

    @Builder
    public Item(final MarketItemId id, final ProductId productId, final ItemId itemId, final String marketCode,
                final TradeType tradeType, final UpdateId updateId, final Money price, final long revision,
                final Instant collectedAt, final Instant validUntil, final boolean active) {
        super(id);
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

    public void update(final UpdateId nextId, final Money nextPrice, final long nextRevision,
                       final Instant nextCollectedAt, final Instant nextValidUntil) {
        updateId = nextId;
        price = nextPrice;
        revision = nextRevision;
        collectedAt = nextCollectedAt;
        validUntil = nextValidUntil;
        active = true;
    }

    public void updateInactive(final UpdateId nextId, final long nextRevision,
                               final Instant nextCollectedAt, final Instant nextValidUntil) {
        updateId = nextId;
        revision = nextRevision;
        collectedAt = nextCollectedAt;
        validUntil = nextValidUntil;
        active = false;
    }

    public void updateActive(final boolean next) {
        active = next;
    }

    public void updateHistory(final ItemHistory history) {
        updateId = history.previousUpdateId();
        price = history.price();
        revision = history.revision();
        collectedAt = history.collectedAt();
        validUntil = history.validUntil();
        active = history.active();
    }

    public ItemHistory constructHistory() {
        return ItemHistory.builder()
                .id(new ItemHistoryId(UUID.randomUUID()))
                .itemId(itemId)
                .previousUpdateId(updateId)
                .price(price)
                .revision(revision)
                .collectedAt(collectedAt)
                .validUntil(validUntil)
                .active(active)
                .build();
    }
}
