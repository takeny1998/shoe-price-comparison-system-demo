package demo.collection.domain.event;

import demo.collection.domain.entity.Collection;
import java.time.Instant;
import lombok.Builder;

public final class CollectionItemUnchangedEvent extends CollectionEvent {
    @Builder
    public CollectionItemUnchangedEvent(final Collection collection, final Instant createdAt) {
        super(collection, createdAt);
    }
}
