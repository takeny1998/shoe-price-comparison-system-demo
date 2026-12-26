package demo.collection.domain.event;

import demo.collection.domain.entity.Collection;
import demo.common.domain.valueobject.ItemId;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

@Accessors(fluent = true)
public final class CollectionItemUpdatedEvent extends CollectionEvent {
    @Getter
    private final ItemId itemId;

    @Builder
    public CollectionItemUpdatedEvent(final Collection collection, final ItemId itemId, final Instant createdAt) {
        super(collection, createdAt);
        this.itemId = itemId;
    }
}
