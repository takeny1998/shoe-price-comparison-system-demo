package demo.market.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.valueobject.ItemHistoryId;
import demo.market.domain.valueobject.UpdateId;
import java.time.Instant;
import lombok.Builder;

@Builder
public record ItemHistoryEntity(ItemHistoryId id, ItemId itemId, UpdateId previousUpdateId, Money price,
                                long revision, Instant collectedAt, Instant validUntil, boolean active) {}
