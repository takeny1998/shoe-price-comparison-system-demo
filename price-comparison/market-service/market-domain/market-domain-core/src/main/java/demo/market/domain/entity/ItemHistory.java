package demo.market.domain.entity;

import demo.common.domain.entity.BaseEntity;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.valueobject.ItemHistoryId;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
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
    private final Instant collectedAt;
    private final Instant validUntil;
    private final boolean active;

    @Builder
    public ItemHistory(final ItemHistoryId id, final ItemId itemId, final UpdateId previousUpdateId, final Money price,
                       final long revision, final Instant collectedAt, final Instant validUntil, final boolean active) {
        super(id);
        this.itemId = itemId;
        this.previousUpdateId = previousUpdateId;
        this.price = price;
        this.revision = revision;
        this.collectedAt = collectedAt;
        this.validUntil = validUntil;
        this.active = active;
    }
}
